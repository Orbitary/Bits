/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.gui;

import net.fabricmc.fabric.api.menu.v1.FabricMenuProvider;
import net.kyori.adventure.text.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.lifecycle.manager.BitsModule;
import xyz.orbitary.bits.mc.module.gui.GuiMenu;
import xyz.orbitary.bits.mc.module.gui.GuiPlatform;
import xyz.orbitary.bits.mc.module.gui.GuiSessions;
import xyz.orbitary.bits.mc.sendable.FabricComponents;
import xyz.orbitary.bits.module.gui.Gui;
import xyz.orbitary.bits.module.gui.Window;

import java.util.OptionalInt;

/**
 * Shows GUIs to players on a Fabric server as vanilla chest and hopper menus. Each player has one stack of windows,
 * and the menu is opened without closing the current screen, so the mouse stays where it is.
 * <p>
 * Items are vanilla {@link ItemStack}s. Spectators can click these menus, which vanilla does not allow for other
 * menus.
 *
 * @since 0.4.0
 */
public final class FabricGuis implements BitsModule {

    private final GuiSessions<ItemStack> sessions = GuiSessions.of(new FabricGuiPlatform());

    /**
     * Opens the GUI for the player, on top of the windows the player already has open.
     *
     * @param player the player
     * @param gui    the GUI
     *
     * @throws IllegalStateException if the GUI has glyphs but no glyph hook, which is thrown before the screen changes
     *
     * @since 0.4.0
     */
    public void open(ServerPlayer player, Gui<ItemStack> gui) {
        sessions.open(player, gui);
    }

    /**
     * Closes the top window of the player and shows the one below it. When no window is below, the screen closes.
     *
     * @param player the player
     *
     * @since 0.4.0
     */
    public void back(ServerPlayer player) {
        sessions.back(player);
    }

    /**
     * Closes every window of the player and the player's screen when it shows one of these GUIs.
     *
     * @param player the player
     *
     * @since 0.4.0
     */
    public void closeAll(ServerPlayer player) {
        sessions.closeAll(player);
    }

    /**
     * Marks the top window of every player dirty, so each re-renders on its next tick.
     *
     * @since 0.4.0
     */
    public void updateAll() {
        sessions.updateAll();
    }

    /**
     * @return the number of players that have at least one open window
     *
     * @since 0.4.0
     */
    public int openWindows() {
        return sessions.openWindows();
    }

    private static final class FabricGuiPlatform implements GuiPlatform<ItemStack> {

        @Override
        public ItemStack toItemStack(ItemStack item) {
            return item.copy();
        }

        @Override
        public net.minecraft.network.chat.Component toComponent(Component component) {
            return FabricComponents.asVanilla(component);
        }

        @Override
        public GuiMenu<ItemStack> menu(int containerId, ServerPlayer player, GuiSessions<ItemStack> sessions, Window<ItemStack> window) {
            return new FabricGuiMenu(containerId, player, sessions, window);
        }

        @Override
        public OptionalInt open(ServerPlayer player, MenuProvider provider) {
            return player.openMenu(new KeepScreen(provider));
        }

    }

    private static final class FabricGuiMenu extends GuiMenu<ItemStack> {

        private FabricGuiMenu(int containerId, ServerPlayer player, GuiSessions<ItemStack> sessions, Window<ItemStack> window) {
            super(containerId, player, sessions, window);
        }

    }

    private record KeepScreen(MenuProvider provider) implements MenuProvider, FabricMenuProvider {

        @Override
        public net.minecraft.network.chat.Component getDisplayName() {
            return provider.getDisplayName();
        }

        @Override
        public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
            return provider.createMenu(containerId, inventory, player);
        }

        @Override
        public boolean shouldCloseCurrentScreen() {
            return false;
        }

    }

}
