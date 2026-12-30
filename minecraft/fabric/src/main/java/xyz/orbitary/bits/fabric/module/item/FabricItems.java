/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.kyori.adventure.key.Key;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.lifecycle.manager.BitsModule;
import xyz.orbitary.bits.mc.module.item.ClickGuard;
import xyz.orbitary.bits.mc.module.item.CooldownReservations;
import xyz.orbitary.bits.mc.module.item.ItemEngine;
import xyz.orbitary.bits.mc.module.item.ItemViews;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemDispatcher;
import xyz.orbitary.bits.module.item.ItemRegistry;
import xyz.orbitary.bits.module.item.ItemValue;
import xyz.orbitary.bits.module.item.LoreLayout;
import xyz.orbitary.bits.module.item.Trigger;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The custom items of a Fabric server. Items are scanned or registered before the server starts, built once its
 * registries exist, shown to vanilla clients as lore and names, and updated when players receive them. Nothing is
 * registered in a vanilla registry.
 *
 * @since 0.4.0
 */
public final class FabricItems implements BitsModule {
    private static volatile @Nullable FabricItems active;
    private volatile @Nullable MinecraftServer server;

    private final ItemRegistry<FabricItemDefinition> registry;
    private final LoreLayout layout;
    private final List<Consumer<FabricItemDefinition>> defaults = new ArrayList<>();
    final ClickGuard clicks = ClickGuard.of();
    final CooldownReservations reservations = CooldownReservations.of();
    private volatile @Nullable ItemEngine<FabricItemDefinition> engine;
    private boolean entityClicks = true;

    /**
     * Creates the items of one server. The server's lifecycle and player events are hooked here.
     *
     * @param namespace the namespace of item IDs that are given without one
     * @param layout    the layout that turns definitions into lore
     *
     * @since 0.4.0
     */
    public FabricItems(String namespace, LoreLayout layout) {
        this.registry = new ItemRegistry<>(namespace);
        this.layout = layout;
        ServerLifecycleEvents.SERVER_STARTED.register(this::start);
        ServerTickEvents.END_SERVER_TICK.register(this::endTick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onQuit(handler.getPlayer()));
        FabricItemEvents.register();
    }

    /**
     * @return the items of the server that is running, or {@code null} before the items are started
     *
     * @since 0.4.0
     */
    public static @Nullable FabricItems current() {
        return active;
    }

    @Nullable MinecraftServer server() {
        return server;
    }

    /**
     * Turns off the Bits source of {@code RIGHT_CLICK_ENTITY} and {@code CLICKED}, so that the server can dispatch both
     * itself. Attacks on entities are not affected.
     *
     * @param enabled whether the Bits source is on
     *
     * @since 0.4.0
     */
    public void entityClicks(boolean enabled) {
        entityClicks = enabled;
    }

    /**
     * @return the registry that items are scanned or registered into before the server starts
     *
     * @since 0.4.0
     */
    public ItemRegistry<FabricItemDefinition> registry() {
        return registry;
    }

    /**
     * Adds a step that runs before every item's {@code define}, for settings shared by all items.
     *
     * @param preset the step to run on each definition
     *
     * @since 0.4.0
     */
    public void defaults(Consumer<FabricItemDefinition> preset) {
        defaults.add(preset);
    }

    /**
     * Builds the registered items and shows them to players. Called when the server has started.
     *
     * @param server the started server
     *
     * @throws IllegalStateException when the items are already started
     *
     * @since 0.4.0
     */
    public void start(MinecraftServer server) {
        FabricItemPlatform platform = new FabricItemPlatform(server, layout, defaults);
        ItemEngine<FabricItemDefinition> started = new ItemEngine<>(platform);
        started.start(registry);
        engine = started;
        this.server = server;
        active = this;
        ItemViews.install(started.view());
    }

    /**
     * @return the engine that builds, finds, updates, shows and dispatches the items
     *
     * @throws IllegalStateException when the items are not started
     *
     * @since 0.4.0
     */
    public ItemEngine<FabricItemDefinition> engine() {
        ItemEngine<FabricItemDefinition> current = engine;
        if (current == null) throw new IllegalStateException("The custom items are not started");
        return current;
    }

    /**
     * @param item the registered item
     *
     * @return a new stack of the item
     *
     * @throws IllegalStateException when the items are not started
     * @throws IllegalArgumentException when the item is not registered in this module
     *
     * @since 0.4.0
     */
    public ItemStack stack(CustomItem<FabricItemDefinition> item) {
        return engine().stack(item);
    }

    /**
     * @param type the class of an item registered by its class annotation
     * @param <T>  the item type
     *
     * @return a new stack of the item
     *
     * @throws IllegalStateException when the items are not started
     * @throws IllegalArgumentException when no item of the type is registered
     *
     * @since 0.4.0
     */
    public <T extends CustomItem<FabricItemDefinition>> ItemStack stack(Class<T> type) {
        return stack(registry.item(type).orElseThrow(() -> new IllegalArgumentException("No custom item is registered for " + type.getName())));
    }

    /**
     * @param stack the stack to read
     *
     * @return the registered item of the stack, following replaced IDs
     *
     * @throws IllegalStateException when the items are not started
     *
     * @since 0.4.0
     */
    public Optional<CustomItem<FabricItemDefinition>> item(ItemStack stack) {
        return engine().item(stack);
    }

    /**
     * @param stack the stack to read
     * @param value the value to read
     * @param <T>   the value type
     *
     * @return the value saved on the stack, else the definition's value, else the default
     *
     * @throws IllegalStateException when the items are not started
     *
     * @since 0.4.0
     */
    public <T> T value(ItemStack stack, ItemValue<T> value) {
        return engine().value(stack, value);
    }

    /**
     * Saves a value on a custom stack, so that it wins over the definition from then on.
     *
     * @param stack the custom item stack to change
     * @param value the value to save
     * @param data  the value to save
     * @param <T>   the value type
     *
     * @throws IllegalStateException when the items are not started
     * @throws IllegalArgumentException when the stack is not a custom item
     *
     * @since 0.4.0
     */
    public <T> void value(ItemStack stack, ItemValue<T> value, T data) {
        engine().value(stack, value, data);
    }

    /**
     * @param stack  the stored stack
     * @param viewer the player who sees the stack
     *
     * @return a copy with the viewer's name and lore, or the same stack when it is not a custom item
     *
     * @throws IllegalStateException when the items are not started
     *
     * @since 0.4.0
     */
    public ItemStack render(ItemStack stack, ServerPlayer viewer) {
        return engine().render(stack, viewer);
    }

    /**
     * Makes every shown stack of one player stale, so the next packet resends them.
     *
     * @param viewer the player whose shown stacks are refreshed
     *
     * @throws IllegalStateException when the items are not started
     *
     * @since 0.4.0
     */
    public void refreshView(ServerPlayer viewer) {
        engine().refreshView(viewer.getUUID());
    }

    /**
     * Makes stacks with the old ID count as the new one, before they are updated.
     *
     * @param oldId the ID that stacks still carry
     * @param newId the ID that replaces it
     *
     * @since 0.4.0
     */
    public void replacedBy(Key oldId, Key newId) {
        registry.replacedBy(oldId, newId);
    }

    /**
     * Runs the handlers of a trigger for one use of an item.
     *
     * @param trigger the kind of use that the platform reported
     * @param context what the handlers know about the use
     * @param <C>     the context type of the trigger
     *
     * @return the result of the dispatch and whether vanilla must be blocked
     *
     * @throws IllegalStateException when the items are not started
     *
     * @since 0.4.0
     */
    public <C extends ItemContext> ItemDispatcher.Outcome dispatch(Trigger<C> trigger, C context) {
        return engine().dispatch(trigger, context);
    }

    /**
     * Brings a stack up to date with its definition, returning the same object when nothing changed or the items are
     * not started.
     *
     * @param stack the stored stack
     *
     * @return the updated stack
     *
     * @since 0.4.0
     */
    public static ItemStack update(ItemStack stack) {
        FabricItems current = active;
        return current == null ? stack : current.engine().update(stack);
    }

    boolean entityClicks() {
        return entityClicks;
    }

    boolean usable(LivingEntity entity, CustomItem<FabricItemDefinition> item) {
        return engine().definition(item).isAlwaysUsable() || FabricItemEvents.USE.invoker().allow(entity, item);
    }

    boolean unknown(ItemStack stack) {
        return engine().id(stack).isPresent() && item(stack).isEmpty();
    }

    boolean onCooldown(ServerPlayer player, ItemStack stack) {
        ItemCooldowns vanilla = player.getCooldowns();
        return vanilla.isOnCooldown(stack) || reservations.reserved(player.getUUID(), vanilla.getCooldownGroup(stack));
    }

    void reserveCooldown(ServerPlayer player, ItemStack stack, int ticks) {
        reservations.reserve(player.getUUID(), player.getCooldowns().getCooldownGroup(stack), ticks);
    }

    void endHeld(ServerPlayer player) {
        UUID id = player.getUUID();
        for (CustomItem<FabricItemDefinition> item : registry.items()) {
            item.endHeld(id);
        }
    }

    void takeLater(ServerPlayer player, InteractionHand hand, CustomItem<FabricItemDefinition> item, int amount) {
        if (amount < 1) return;
        MinecraftServer running = player.level().getServer();
        running.schedule(running.wrapRunnable(() -> {
            ItemStack held = player.getItemInHand(hand);
            if (held.isEmpty() || item(held).orElse(null) != item) return;
            if (held.getCount() <= amount) player.setItemInHand(hand, ItemStack.EMPTY);
            else held.shrink(amount);
        }));
    }

    private void endTick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            reservations.flush(player.getUUID(), player.getCooldowns());
        }
    }

    private void onQuit(ServerPlayer player) {
        UUID id = player.getUUID();
        clicks.clear(id);
        reservations.clear(id);
        for (CustomItem<FabricItemDefinition> item : registry.items()) {
            item.clearPlayer(id);
        }
    }

    private static void onJoin(ServerPlayer player) {
        updateContainer(player.getInventory());
        updateContainer(player.getEnderChestInventory());
    }

    private static void updateContainer(Container container) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            ItemStack updated = update(stack);
            if (updated != stack) container.setItem(slot, updated);
        }
    }

}
