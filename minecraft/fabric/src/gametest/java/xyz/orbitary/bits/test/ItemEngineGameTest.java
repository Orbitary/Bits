/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import xyz.orbitary.bits.mc.module.item.ItemEngine;
import xyz.orbitary.bits.mc.module.item.ItemPlatform;
import xyz.orbitary.bits.mc.module.item.ItemTag;
import xyz.orbitary.bits.mc.sendable.FabricComponents;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemDefinition;
import xyz.orbitary.bits.module.item.ItemRegistry;
import xyz.orbitary.bits.module.item.ItemValue;
import xyz.orbitary.bits.module.item.LoreComponent;
import xyz.orbitary.bits.module.item.LoreLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class ItemEngineGameTest {
    private static final Key PAPER = Key.key("bits_test:paper");
    private static final Key OLD = Key.key("bits_test:old");
    private static final Key NEW = Key.key("bits_test:new");
    private static final Key OTHER = Key.key("bits_test:other");
    private static final Key NOTE = Key.key("bits_test:note");
    private static final ItemValue<Integer> LEVEL = ItemValue.of(Key.key("bits_test:level"), Integer.class, 1);

    @GameTest
    public void buildAndLookup(GameTestHelper helper) {
        run(helper, ItemEngineGameTest::checkBuildAndLookup);
    }

    @GameTest
    public void valueOrder(GameTestHelper helper) {
        run(helper, ItemEngineGameTest::checkValueOrder);
    }

    @GameTest
    public void updateOnHashChange(GameTestHelper helper) {
        run(helper, ItemEngineGameTest::checkUpdateOnHashChange);
    }

    @GameTest
    public void dataStepsRunOnceInOrder(GameTestHelper helper) {
        run(helper, ItemEngineGameTest::checkDataStepsRunOnceInOrder);
    }

    @GameTest
    public void failingStepKeepsStack(GameTestHelper helper) {
        run(helper, ItemEngineGameTest::checkFailingStepKeepsStack);
    }

    @GameTest
    public void keepUpToDateFalse(GameTestHelper helper) {
        run(helper, ItemEngineGameTest::checkKeepUpToDateFalse);
    }

    @GameTest
    public void unknownId(GameTestHelper helper) {
        run(helper, ItemEngineGameTest::checkUnknownId);
    }

    @GameTest
    public void renamedId(GameTestHelper helper) {
        run(helper, ItemEngineGameTest::checkRenamedId);
    }

    @GameTest
    public void loreForTwoLanguages(GameTestHelper helper) {
        run(helper, ItemEngineGameTest::checkLoreForTwoLanguages);
    }

    private static void checkBuildAndLookup(GameTestHelper helper) {
        Started started = start(helper, PAPER, definition -> definition.stackSize = 8);
        ItemEngine<Definition> engine = started.engine();
        ItemStack stack = engine.stack(started.item());
        check(stack.getItem() == Items.PAPER, "base item, saw " + stack.getItem());
        check(stack.getMaxStackSize() == 8, "definition component, saw " + stack.getMaxStackSize());
        check(engine.id(stack).equals(Optional.of(PAPER)), "saved ID, saw " + engine.id(stack));
        check(engine.item(stack).orElseThrow() == started.item(), "lookup finds the item");
        check(engine.value(stack, LEVEL) == 1, "no value set, so the default");
    }

    private static void checkValueOrder(GameTestHelper helper) {
        Started defined = start(helper, PAPER, definition -> definition.set(LEVEL, 5));
        ItemStack stack = defined.engine().stack(defined.item());
        check(defined.engine().value(stack, LEVEL) == 5, "definition value");
        defined.engine().value(stack, LEVEL, 9);
        check(defined.engine().value(stack, LEVEL) == 9, "stack value wins, saw " + defined.engine().value(stack, LEVEL));
        Started plain = start(helper, OTHER, definition -> {});
        ItemStack bare = plain.engine().stack(plain.item());
        check(plain.engine().value(bare, LEVEL) == 1, "no definition value, so the default");
    }

    private static void checkUpdateOnHashChange(GameTestHelper helper) {
        Settings settings = new Settings(64, true);
        Started before = start(helper, PAPER, settings::apply);
        ItemStack stored = before.engine().stack(before.item());
        settings.stackSize = 16;
        ItemEngine<Definition> after = start(helper, PAPER, settings::apply).engine();
        ItemStack updated = after.update(stored);
        check(updated != stored, "a changed hash rebuilds the stack");
        check(updated.getMaxStackSize() == 16, "the new definition applies, saw " + updated.getMaxStackSize());
        check(after.update(updated) == updated, "an updated stack is kept");
        check(stored.getMaxStackSize() == 64, "the stored stack is not changed");
    }

    private static void checkDataStepsRunOnceInOrder(GameTestHelper helper) {
        List<Integer> ran = new ArrayList<>();
        Started started = start(helper, PAPER, definition -> definition
          .dataStep(1, data -> {
              ran.add(1);
              data.put(NOTE, "\"one\"");
          })
          .dataStep(2, data -> {
              ran.add(2);
              data.put(NOTE, "\"two\"");
          }));
        ItemEngine<Definition> engine = started.engine();
        ItemStack stack = withVersion(engine.stack(started.item()), 0);
        ItemStack updated = engine.update(stack);
        check(ran.equals(List.of(1, 2)), "steps run once and in order, saw " + ran);
        ItemTag tag = ItemTag.read(updated).orElseThrow();
        check(tag.version() == 2, "version is the last step, saw " + tag.version());
        check(tag.data().get(NOTE).equals(Optional.of("\"two\"")), "the later step wins");
        check(engine.update(updated) == updated && ran.size() == 2, "steps do not run again");
    }

    private static void checkFailingStepKeepsStack(GameTestHelper helper) {
        Started started = start(helper, PAPER, definition -> definition.dataStep(1, data -> {
            throw new IllegalStateException("broken step");
        }));
        ItemStack stack = withVersion(started.engine().stack(started.item()), 0);
        check(started.engine().update(stack) == stack, "a failing step keeps the original stack");
    }

    private static void checkKeepUpToDateFalse(GameTestHelper helper) {
        Settings settings = new Settings(64, false);
        Started before = start(helper, PAPER, settings::apply);
        ItemStack stored = before.engine().stack(before.item());
        settings.stackSize = 16;
        ItemEngine<Definition> after = start(helper, PAPER, settings::apply).engine();
        check(after.update(stored) == stored, "a definition that does not follow changes is kept");
    }

    private static void checkUnknownId(GameTestHelper helper) {
        Started started = start(helper, PAPER, definition -> {});
        ItemStack stack = started.engine().stack(started.item());
        ItemEngine<Definition> other = start(helper, OTHER, definition -> {}).engine();
        check(other.item(stack).isEmpty(), "an unknown ID has no item");
        check(other.id(stack).equals(Optional.of(PAPER)), "the ID is kept, saw " + other.id(stack));
        check(other.update(stack) == stack, "an unknown stack is not updated");
        check(other.value(stack, LEVEL) == 1, "an unknown stack reads the default");
        ItemStack shown = other.render(stack, helper.makeMockServerPlayerInLevel());
        check(lore(shown).contains("Unknown item bits_test:paper"), "unknown lore, saw " + lore(shown));
    }

    private static void checkRenamedId(GameTestHelper helper) {
        Settings settings = new Settings(64, true);
        Started before = start(helper, OLD, settings::apply);
        ItemStack stack = before.engine().stack(before.item());
        CustomItem<Definition> replacement = new Configured(settings::apply);
        ItemRegistry<Definition> registry = new ItemRegistry<>("bits_test");
        registry.register(NEW, replacement);
        registry.replacedBy(OLD, NEW);
        ItemEngine<Definition> after = engine(helper, registry);
        ItemStack updated = after.update(stack);
        check(after.item(stack).orElseThrow() == replacement, "the old ID resolves to the replacement");
        check(ItemTag.read(updated).orElseThrow().id().equals(NEW), "the stack takes the new ID");
        check(after.update(updated) == updated, "a replaced stack is then kept");
    }

    private static void checkLoreForTwoLanguages(GameTestHelper helper) {
        Started started = start(helper, PAPER, definition -> definition.lore(new LoreComponent.Dynamic(context ->
          List.of(new LoreComponent.Line(Component.text("language " + context.locale().getLanguage()))))));
        ItemEngine<Definition> engine = started.engine();
        ItemStack stack = engine.stack(started.item());
        ServerPlayer english = helper.makeMockServerPlayerInLevel();
        ServerPlayer french = helper.makeMockServerPlayerInLevel();
        french.updateOptions(language("fr_fr"));
        check(lore(engine.render(stack, english)).contains("language en"), "english lore, saw " + lore(engine.render(stack, english)));
        check(lore(engine.render(stack, french)).contains("language fr"), "french lore, saw " + lore(engine.render(stack, french)));
        check(stack.getOrDefault(DataComponents.LORE, net.minecraft.world.item.component.ItemLore.EMPTY).lines().isEmpty(), "rendering stores no lore");
    }

    private static void run(GameTestHelper helper, Consumer<GameTestHelper> scenario) {
        try {
            scenario.accept(helper);
        } catch (AssertionError error) {
            helper.fail(net.minecraft.network.chat.Component.literal(String.valueOf(error.getMessage())));
        }
        helper.succeed();
    }

    private static Started start(GameTestHelper helper, Key id, Consumer<Definition> settings) {
        CustomItem<Definition> item = new Configured(settings);
        ItemRegistry<Definition> registry = new ItemRegistry<>("bits_test");
        registry.register(id, item);
        return new Started(engine(helper, registry), item);
    }

    private static ItemEngine<Definition> engine(GameTestHelper helper, ItemRegistry<Definition> registry) {
        ItemEngine<Definition> engine = new ItemEngine<>(new Platform(helper.getLevel().registryAccess()));
        engine.start(registry);
        return engine;
    }

    private static ItemStack withVersion(ItemStack stack, int version) {
        ItemTag tag = ItemTag.read(stack).orElseThrow();
        new ItemTag(tag.id(), tag.hash(), version, tag.data()).write(stack);
        return stack;
    }

    private static ClientInformation language(String language) {
        ClientInformation base = ClientInformation.createDefault();
        return new ClientInformation(language, base.viewDistance(), base.chatVisibility(), base.chatColors(), base.modelCustomisation(), base.mainHand(), base.textFilteringEnabled(), base.allowsListing(), base.particleStatus());
    }

    private static String lore(ItemStack stack) {
        ItemLore lore = stack.get(DataComponents.LORE);
        return lore == null ? "" : lore.lines().stream().map(net.minecraft.network.chat.Component::getString).collect(Collectors.joining("\n"));
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    private record Started(ItemEngine<Definition> engine, CustomItem<Definition> item) {}

    private static final class Definition extends ItemDefinition<Definition> {
        private Item base = Items.PAPER;
        private int stackSize = 64;
    }

    private static final class Settings {
        private int stackSize;
        private final boolean keepUpToDate;

        private Settings(int stackSize, boolean keepUpToDate) {
            this.stackSize = stackSize;
            this.keepUpToDate = keepUpToDate;
        }

        private void apply(Definition definition) {
            definition.stackSize = stackSize;
            definition.keepUpToDate(keepUpToDate);
        }
    }

    private static final class Configured extends CustomItem<Definition> {
        private final Consumer<Definition> settings;

        private Configured(Consumer<Definition> settings) {
            this.settings = settings;
        }

        @Override
        protected void define(Definition item) {
            settings.accept(item);
        }
    }

    private static final class Platform implements ItemPlatform<Definition> {
        private final RegistryAccess registries;

        private Platform(RegistryAccess registries) {
            this.registries = registries;
        }

        @Override
        public Definition definition(CustomItem<Definition> item) {
            Definition definition = new Definition();
            item.defineOn(definition);
            return definition;
        }

        @Override
        public ItemStack build(Definition definition) {
            ItemStack stack = new ItemStack(definition.base);
            stack.set(DataComponents.MAX_STACK_SIZE, definition.stackSize);
            return stack;
        }

        @Override
        public RegistryAccess registries() {
            return registries;
        }

        @Override
        public net.minecraft.network.chat.Component toComponent(Component component) {
            return FabricComponents.asVanilla(component);
        }

        @Override
        public LoreLayout layout() {
            return new LoreLayout();
        }

        @Override
        public Set<DataComponentType<?>> kept(Definition definition) {
            return Set.of();
        }
    }
}
