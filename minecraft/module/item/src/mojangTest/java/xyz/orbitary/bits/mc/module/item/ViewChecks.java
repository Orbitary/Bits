/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuConstructor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;

import java.util.function.Function;

public final class ViewChecks {
    private final TestView view;

    public ViewChecks(Function<net.kyori.adventure.text.Component, Component> toVanilla) {
        this.view = new TestView(toVanilla);
        ItemViews.install(view);
    }

    public void rendersWithoutChangingTheStoredStack(ServerLevel level) {
        TestClient player = new TestClient(level, GameType.SURVIVAL, "en_us");
        ItemStack stored = TestView.item(Items.PAPER, 5);
        player.server.getInventory().setItem(0, stored.copy());
        equal(player.tick(), 1, "one update for the new item");
        shows(player.client.inventoryMenu.getSlot(36).getItem(), "en");
        check(ItemStack.matches(stored, player.server.getInventory().getItem(0)), "stored stack is unchanged");

        int renders = view.renders;
        for (int i = 0; i < 20; i++) equal(player.tick(), 0, "idle ticks send nothing");
        equal(view.renders, renders, "idle ticks render nothing");

        player.server.getInventory().getItem(0).shrink(1);
        equal(player.tick(), 1, "one update for a changed count");
        player.leave();
    }

    public void clicksStayPredicted(ServerLevel level) {
        TestClient player = new TestClient(level, GameType.SURVIVAL, "en_us");
        player.server.getInventory().setItem(0, TestView.item(Items.PAPER, 8));
        player.server.getInventory().setItem(1, TestView.item(Items.PAPER, 3));
        player.tick();

        equal(player.click(36, 0, ContainerInput.PICKUP), 0, "pick up");
        equal(player.click(9, 1, ContainerInput.PICKUP), 0, "place one");
        equal(player.click(-999, 0, ContainerInput.QUICK_CRAFT), 0, "drag start");
        equal(player.click(10, 1, ContainerInput.QUICK_CRAFT), 0, "drag over one");
        equal(player.click(11, 1, ContainerInput.QUICK_CRAFT), 0, "drag over two");
        equal(player.click(-999, 2, ContainerInput.QUICK_CRAFT), 0, "drag end");
        equal(player.click(12, 0, ContainerInput.PICKUP), 0, "put down the rest");
        equal(player.click(12, 0, ContainerInput.QUICK_MOVE), 0, "shift click");
        equal(player.click(37, 4, ContainerInput.SWAP), 0, "number key swap");
        equal(player.click(9, 0, ContainerInput.PICKUP), 0, "pick up again");
        equal(player.click(9, 0, ContainerInput.PICKUP_ALL), 0, "double click");
        same(player);
        player.leave();
    }

    public void wrongPredictionsAreCorrected(ServerLevel level) {
        TestClient player = new TestClient(level, GameType.SURVIVAL, "en_us");
        player.server.getInventory().setItem(0, TestView.item(Items.PAPER, 8));
        player.tick();
        player.client.inventoryMenu.getSlot(36).getItem().setCount(2);
        check(player.click(36, 0, ContainerInput.PICKUP) > 0, "a wrong client is corrected");
        same(player);
        player.leave();
    }

    public void twoLanguagesShareOneChest(ServerLevel level) {
        TestClient english = new TestClient(level, GameType.SURVIVAL, "en_us");
        TestClient french = new TestClient(level, GameType.SURVIVAL, "fr_fr");
        SimpleContainer chest = new SimpleContainer(27);
        ItemStack stored = TestView.item(Items.PAPER, 4);
        chest.setItem(0, stored.copy());
        for (TestClient player : new TestClient[]{english, french}) {
            open(player, (id, inventory, _) -> ChestMenu.threeRows(id, inventory, chest), (id, inventory, _) -> ChestMenu.threeRows(id, inventory));
        }
        shows(english.client.containerMenu.getSlot(0).getItem(), "en");
        shows(french.client.containerMenu.getSlot(0).getItem(), "fr");
        check(ItemStack.matches(stored, chest.getItem(0)), "chest stack is unchanged");

        equal(english.click(0, 0, ContainerInput.QUICK_MOVE), 0, "taking it is predicted");
        equal(french.tick(), 1, "the other viewer sees it leave");
        check(french.client.containerMenu.getSlot(0).getItem().isEmpty(), "slot is empty for the other viewer");
        english.leave();
        french.leave();
    }

    public void languageChangeRefreshes(ServerLevel level) {
        TestClient player = new TestClient(level, GameType.SURVIVAL, "en_us");
        player.server.getInventory().setItem(0, TestView.item(Items.PAPER, 1));
        player.tick();
        player.server.updateOptions(TestClient.language("fr_fr"));
        equal(player.tick(), 1, "one update after a language change");
        shows(player.client.inventoryMenu.getSlot(36).getItem(), "fr");
        player.leave();
    }

    public void creativeRoundTripStaysClean(ServerLevel level) {
        TestClient player = new TestClient(level, GameType.CREATIVE, "en_us");
        ItemStack stored = TestView.item(Items.PAPER, 2);
        player.server.getInventory().setItem(0, stored.copy());
        player.tick();
        ItemStack shown = player.client.inventoryMenu.getSlot(36).getItem().copy();

        equal(player.creative(37, shown), 0, "a faithful copy needs no resend");
        check(ItemStack.matches(stored, player.server.getInventory().getItem(1)), "generated text is not saved");

        shown.set(DataComponents.ITEM_NAME, Component.literal("Forged"));
        check(player.creative(38, shown) > 0, "forged text is replaced");
        check(ItemStack.matches(stored, player.server.getInventory().getItem(2)), "forged text is not saved");
        shows(player.client.inventoryMenu.getSlot(38).getItem(), "en");
        player.leave();
    }

    public void anvilRenameSurvives(ServerLevel level) {
        TestClient player = new TestClient(level, GameType.SURVIVAL, "en_us");
        player.server.getInventory().setItem(0, TestView.item(Items.IRON_SWORD, 1));
        player.server.setExperienceLevels(30);
        player.client.experienceLevel = 30;
        BlockPos pos = player.server.blockPosition().east();
        BlockState previous = level.getBlockState(pos);
        level.setBlockAndUpdate(pos, Blocks.ANVIL.defaultBlockState());
        try {
            ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
            open(player, (id, inventory, _) -> new AnvilMenu(id, inventory, access), (id, inventory, _) -> new AnvilMenu(id, inventory));
            player.click(30, 0, ContainerInput.QUICK_MOVE);
            ((AnvilMenu) player.client.containerMenu).setItemName("Zoomer");
            ((AnvilMenu) player.server.containerMenu).setItemName("Zoomer");
            player.tick();
            ItemStack result = player.client.containerMenu.getSlot(2).getItem();
            check(result.getHoverName().getString().equals("Zoomer"), "client sees the rename, saw " + result.getHoverName().getString());
            ItemStack storedResult = player.server.containerMenu.getSlot(2).getItem();
            check(storedResult.has(DataComponents.CUSTOM_NAME) && storedResult.getOrDefault(DataComponents.LORE, net.minecraft.world.item.component.ItemLore.EMPTY).lines().isEmpty(), "only the rename is stored");
            player.leave();
        } finally {
            level.setBlockAndUpdate(pos, previous);
        }
    }

    public void craftingResultIsRendered(ServerLevel level) {
        TestClient player = new TestClient(level, GameType.SURVIVAL, "en_us");
        ContainerLevelAccess access = ContainerLevelAccess.create(level, level.getRespawnData().pos());
        open(player, (id, inventory, _) -> new CraftingMenu(id, inventory, access), (id, inventory, _) -> new CraftingMenu(id, inventory));
        ItemStack sword = TestView.item(Items.IRON_SWORD, 1);
        sword.setDamageValue(100);
        player.server.containerMenu.getSlot(1).set(sword.copy());
        player.server.containerMenu.getSlot(2).set(sword.copy());
        player.tick();
        ItemStack stored = player.server.containerMenu.getSlot(0).getItem();
        check(!stored.isEmpty(), "repair recipe gives a result");
        ItemStack shown = player.client.containerMenu.getSlot(0).getItem();
        check(ItemStack.matches(shown, view.render(stored, player.server)), "client shows the rendered result");
        player.leave();
    }

    private static void open(TestClient player, MenuConstructor server, MenuConstructor client) {
        player.server.openMenu(new SimpleMenuProvider(server, Component.literal("test")));
        AbstractContainerMenu mirror = client.createMenu(player.server.containerMenu.containerId, player.client.getInventory(), player.client);
        player.client.containerMenu = java.util.Objects.requireNonNull(mirror);
        player.receive();
        player.tick();
    }

    private static void shows(ItemStack shown, String language) {
        check(shown.getHoverName().getString().equals("Speed Rune"), "rendered name, saw " + shown);
        String lore = String.valueOf(java.util.Objects.requireNonNull(shown.get(DataComponents.LORE)).lines().stream().map(Component::getString).toList());
        check(lore.equals("[INFO, language " + language + "]"), "rendered lore, saw " + lore);
    }

    private void same(TestClient player) {
        for (int i = 0; i < player.server.containerMenu.slots.size(); i++) {
            ItemStack expected = view.render(player.server.containerMenu.getSlot(i).getItem(), player.server);
            check(ItemStack.matches(expected, player.client.containerMenu.getSlot(i).getItem()), "slot " + i + " agrees");
        }
        check(ItemStack.matches(view.render(player.server.containerMenu.getCarried(), player.server), player.client.containerMenu.getCarried()), "cursor agrees");
    }

    private static void equal(int actual, int expected, String what) {
        check(actual == expected, what + ": expected " + expected + ", got " + actual);
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
}
