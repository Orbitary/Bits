/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import com.fasterxml.jackson.core.JsonProcessingException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemData;
import xyz.orbitary.bits.module.item.ItemDefinition;
import xyz.orbitary.bits.module.item.ItemDispatcher;
import xyz.orbitary.bits.module.item.ItemRegistry;
import xyz.orbitary.bits.module.item.ItemValue;
import xyz.orbitary.bits.module.item.LoreContext;
import xyz.orbitary.bits.module.item.LoreLayout;
import xyz.orbitary.bits.module.item.Trigger;
import xyz.orbitary.bits.util.serializer.SerializationManager;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Builds, finds, updates, shows and dispatches the custom items of one platform. Stored stacks never receive name or lore;
 * those are added to a copy for each viewer.
 *
 * @param <D> the platform definition type
 *
 * @since 0.4.0
 */
public final class ItemEngine<D extends ItemDefinition<D>> {
    private static final String ROOT = "bits_item";
    private static final List<DataComponentType<?>> HIDDEN_TOOLTIPS = List.of(
      DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS, DataComponents.ATTRIBUTE_MODIFIERS,
      DataComponents.UNBREAKABLE, DataComponents.CAN_BREAK, DataComponents.CAN_PLACE_ON, DataComponents.DYED_COLOR,
      DataComponents.TRIM, DataComponents.POTION_CONTENTS, DataComponents.BANNER_PATTERNS, DataComponents.FIREWORKS,
      DataComponents.INSTRUMENT, DataComponents.JUKEBOX_PLAYABLE, DataComponents.OMINOUS_BOTTLE_AMPLIFIER,
      DataComponents.WRITTEN_BOOK_CONTENT, DataComponents.MAP_ID, DataComponents.CONTAINER,
      DataComponents.BUNDLE_CONTENTS, DataComponents.CHARGED_PROJECTILES
    );

    private final ItemPlatform<D> platform;
    private final LoreLayout layout;
    private final Map<CustomItem<D>, Built<D>> entries = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> refreshes = new ConcurrentHashMap<>();
    private final Set<String> reported = ConcurrentHashMap.newKeySet();
    private volatile @Nullable ItemRegistry<D> registry;

    /**
     * @param platform the platform that builds and shows the stacks
     *
     * @since 0.4.0
     */
    public ItemEngine(ItemPlatform<D> platform) {
        this.platform = platform;
        this.layout = platform.layout();
    }

    /**
     * Builds every item of the registry and records its hash, so the registry must be complete before the call.
     *
     * @param registry the items of the platform
     *
     * @throws IllegalStateException when the engine is already started
     *
     * @since 0.4.0
     */
    public void start(ItemRegistry<D> registry) {
        if (this.registry != null) throw new IllegalStateException("The item engine is already started");
        for (CustomItem<D> item : registry.items()) {
            D definition = platform.definition(item);
            entries.put(item, new Built<>(definition, ItemFingerprint.of(platform.build(definition), platform.registries()), version(definition)));
        }
        this.registry = registry;
    }

    /**
     * @param item the registered item
     *
     * @return the definition that the item was built from
     *
     * @throws IllegalArgumentException when the item is not registered in this engine
     *
     * @since 0.4.0
     */
    public D definition(CustomItem<D> item) {
        return entry(item).definition();
    }

    /**
     * @param item the registered item
     *
     * @return a new stack of the item, carrying its ID, hash and data version
     *
     * @throws IllegalArgumentException when the item is not registered in this engine
     *
     * @since 0.4.0
     */
    public ItemStack stack(CustomItem<D> item) {
        Built<D> entry = entry(item);
        ItemStack stack = platform.build(entry.definition());
        new ItemTag(item.id(), entry.hash(), entry.version(), ItemData.of(Map.of())).write(stack);
        return stack;
    }

    /**
     * @param stack the stack to read
     *
     * @return the registered item of the stack, following replaced IDs
     *
     * @since 0.4.0
     */
    public Optional<CustomItem<D>> item(ItemStack stack) {
        ItemRegistry<D> current = registry();
        return id(stack).flatMap(id -> current.item(current.resolve(id)));
    }

    /**
     * @param stack the stack to read
     *
     * @return the ID saved on the stack, also when no item is registered under it
     *
     * @since 0.4.0
     */
    public Optional<Key> id(ItemStack stack) {
        return ItemTag.read(stack).map(ItemTag::id);
    }

    /**
     * @param stack the stack to read
     * @param value the value to read
     * @param <T>   the value type
     *
     * @return the value saved on the stack, else the value of the definition, else the default of the value
     *
     * @since 0.4.0
     */
    public <T> T value(ItemStack stack, ItemValue<T> value) {
        Optional<T> stored = stored(stack, value);
        if (stored.isPresent()) return stored.get();
        Optional<T> defined = item(stack).flatMap(item -> entry(item).definition().get(value));
        return defined.orElse(value.defaultValue());
    }

    /**
     * Saves a value on a stack, so it wins over the definition from then on.
     *
     * @param stack the custom item stack to change
     * @param value the value to save
     * @param data  the value to save
     * @param <T>   the value type
     *
     * @throws IllegalArgumentException when the stack is not a custom item or the value cannot be written
     *
     * @since 0.4.0
     */
    public <T> void value(ItemStack stack, ItemValue<T> value, T data) {
        ItemTag tag = ItemTag.read(stack).orElseThrow(() -> new IllegalArgumentException("The stack is not a custom item"));
        ItemData values = ItemData.of(tag.data().asMap());
        values.put(value.key(), json(value, data));
        new ItemTag(tag.id(), tag.hash(), tag.version(), values).write(stack);
    }

    /**
     * Brings a stored stack up to date with its definition. The stack is changed only when its hash, version or ID differs.
     *
     * @param stack the stored stack
     *
     * @return the updated stack, a new object when it changed, otherwise the same object
     *
     * @since 0.4.0
     */
    public ItemStack update(ItemStack stack) {
        Optional<ItemTag> read = ItemTag.read(stack);
        if (read.isEmpty()) return stack;
        ItemTag saved = read.get();
        ItemRegistry<D> current = registry();
        Key id = current.resolve(saved.id());
        Optional<CustomItem<D>> item = current.item(id);
        if (item.isEmpty()) return stack;
        Built<D> entry = entry(item.get());
        if (saved.version() > entry.version()) return stack;
        if (saved.id().equals(id) && saved.hash() == entry.hash() && saved.version() == entry.version()) return stack;
        try {
            return update(stack, saved, id, entry);
        } catch (RuntimeException exception) {
            report("the update of " + id, exception);
            return stack;
        }
    }

    /**
     * Builds the stack that a viewer sees: the stored stack with its translated name, its lore and the vanilla tooltip
     * lines hidden. The stored stack is not changed.
     *
     * @param stack  the stored stack
     * @param viewer the player who sees the stack
     *
     * @return a copy with the viewer's name and lore, or the same stack when it is not a custom item
     *
     * @since 0.4.0
     */
    public ItemStack render(ItemStack stack, ServerPlayer viewer) {
        if (stack.isEmpty() || ItemTag.read(stack).isEmpty()) return stack;
        ItemStack copy = stack.copy();
        decorate(copy, viewer);
        return copy;
    }

    /**
     * Runs the handlers of a trigger for one use of an item.
     *
     * @param trigger the kind of use that the platform reported
     * @param context what the handlers know about the use
     * @param <C>     the context type of the trigger
     *
     * @return the result of the dispatch and whether the platform must block vanilla
     *
     * @throws IllegalArgumentException when the item of the context is not registered in this engine
     *
     * @since 0.4.0
     */
    public <C extends ItemContext> ItemDispatcher.Outcome dispatch(Trigger<C> trigger, C context) {
        return ItemDispatcher.dispatch(entry(context.item()).definition(), trigger, context);
    }

    /**
     * Makes every shown stack of one viewer stale, so the next packet resends them, for example after a change that the
     * lore reads.
     *
     * @param viewer the player whose shown stacks are refreshed
     *
     * @since 0.4.0
     */
    public void refreshView(UUID viewer) {
        refreshes.merge(viewer, 1, Integer::sum);
    }

    /**
     * @return the view that a platform installs with {@link ItemViews#install} so that container packets show the stacks
     *
     * @since 0.4.0
     */
    public ItemView view() {
        return new EngineView<>(this);
    }

    Object viewKey(ServerPlayer viewer) {
        return new ViewKey(layout.viewerKey(viewer.getUUID(), localeOf(viewer)), refreshes.getOrDefault(viewer.getUUID(), 0));
    }

    void decorate(ItemStack copy, ServerPlayer viewer) {
        ItemTag tag = ItemTag.read(copy).orElseThrow(() -> new IllegalArgumentException("The stack is not a custom item"));
        Context context = new Context(viewer, copy);
        List<Component> lines;
        Optional<CustomItem<D>> item = item(copy);
        if (item.isPresent()) {
            D definition = entry(item.get()).definition();
            if (definition.displayName() != null) copy.set(DataComponents.ITEM_NAME, platform.toComponent(layout.name(definition, context)));
            lines = layout.compose(definition, context);
        } else {
            lines = layout.composeUnknown(tag.id(), context);
        }
        if (lines.isEmpty()) {
            copy.remove(DataComponents.LORE);
        } else {
            copy.set(DataComponents.LORE, new ItemLore(lines.stream().map(platform::toComponent).toList()));
        }
        TooltipDisplay display = copy.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        for (DataComponentType<?> type : HIDDEN_TOOLTIPS) {
            display = display.withHidden(type, true);
        }
        copy.set(DataComponents.TOOLTIP_DISPLAY, display);
    }

    void strip(ItemStack stack) {
        ItemStack template = item(stack).map(item -> platform.build(entry(item).definition())).orElseGet(() -> new ItemStack(stack.getItem()));
        stack.set(DataComponents.ITEM_NAME, template.get(DataComponents.ITEM_NAME));
        stack.set(DataComponents.LORE, template.get(DataComponents.LORE));
        stack.set(DataComponents.TOOLTIP_DISPLAY, template.get(DataComponents.TOOLTIP_DISPLAY));
    }

    private ItemStack update(ItemStack stack, ItemTag saved, Key id, Built<D> entry) {
        ItemData data = ItemData.of(saved.data().asMap());
        if (!entry.definition().isKeepUpToDate()) {
            if (id.equals(saved.id())) return stack;
            ItemStack copy = stack.copy();
            new ItemTag(id, saved.hash(), saved.version(), data).write(copy);
            return copy;
        }
        for (ItemDefinition.DataStep step : entry.definition().dataSteps()) {
            if (step.version() > saved.version()) step.step().accept(data);
        }
        Optional<ItemStack> rebuilt = ItemUpdater.rebuild(stack, platform.build(entry.definition()), otherRoots(stack), platform.kept(entry.definition()));
        if (rebuilt.isEmpty()) return stack;
        ItemStack result = rebuilt.get();
        new ItemTag(id, entry.hash(), entry.version(), data).write(result);
        return result;
    }

    private <T> Optional<T> stored(ItemStack stack, ItemValue<T> value) {
        Optional<String> json = ItemTag.read(stack).flatMap(tag -> tag.data().get(value.key()));
        if (json.isEmpty()) return Optional.empty();
        try {
            return Optional.ofNullable(SerializationManager.SERIALIZER.readValue(json.get(), value.type().toRawType()));
        } catch (JsonProcessingException exception) {
            report("the value " + value.key(), exception);
            return Optional.empty();
        }
    }

    private <T> String json(ItemValue<T> value, T data) {
        try {
            return SerializationManager.SERIALIZER.writeValueAsString(data);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Cannot save the value " + value.key(), exception);
        }
    }

    private ItemRegistry<D> registry() {
        ItemRegistry<D> current = registry;
        if (current == null) throw new IllegalStateException("The item engine is not started");
        return current;
    }

    private Built<D> entry(CustomItem<?> item) {
        Built<D> entry = entries.get(item);
        if (entry == null) throw new IllegalArgumentException("The item is not registered in this engine: " + item.getClass().getName());
        return entry;
    }

    private void report(String what, Throwable cause) {
        if (reported.add(what)) Logger.exception("Cannot use " + what, cause);
    }

    private Locale localeOf(ServerPlayer viewer) {
        return Locale.forLanguageTag(viewer.clientInformation().language().replace('_', '-'));
    }

    private static CompoundTag otherRoots(ItemStack stack) {
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag root = custom == null ? new CompoundTag() : custom.copyTag();
        root.remove(ROOT);
        return root;
    }

    private static int version(ItemDefinition<?> definition) {
        return definition.dataSteps().stream().mapToInt(ItemDefinition.DataStep::version).max().orElse(0);
    }

    private record Built<T extends ItemDefinition<T>>(T definition, int hash, int version) {}

    private record ViewKey(Object layout, int refresh) {}

    private final class Context implements LoreContext {
        private final ServerPlayer player;
        private final ItemStack stack;

        private Context(ServerPlayer player, ItemStack stack) {
            this.player = player;
            this.stack = stack;
        }

        @Override
        public UUID viewer() {
            return player.getUUID();
        }

        @Override
        public Locale locale() {
            return localeOf(player);
        }

        @Override
        public int amount() {
            return stack.getCount();
        }

        @Override
        public <T> T get(ItemValue<T> value) {
            return value(stack, value);
        }

        @Override
        public <S> S stack(Class<S> type) {
            return type.cast(stack);
        }
    }
}
