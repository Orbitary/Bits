/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.gui;

import net.kyori.adventure.text.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import xyz.orbitary.bits.module.gui.GuiViewer;
import xyz.orbitary.bits.module.gui.Window;

import java.util.OptionalInt;

/**
 * What a platform supplies to show GUIs as vanilla menus.
 *
 * @param <I> the platform item type
 *
 * @since 0.4.0
 */
public interface GuiPlatform<I> {

    /**
     * @param item the item, already transformed for its viewer
     *
     * @return a new vanilla stack that shows the item, never shared with another slot
     *
     * @since 0.4.0
     */
    ItemStack toItemStack(I item);

    /**
     * @param component the Adventure component
     *
     * @return the vanilla component with the same text and style
     *
     * @since 0.4.0
     */
    net.minecraft.network.chat.Component toComponent(Component component);

    /**
     * Changes an item for one viewer before it is converted, such as lore that depends on the viewer. The item is
     * returned unchanged by default.
     *
     * @param item   the item
     * @param viewer the viewer that sees the item
     *
     * @return the item to convert
     *
     * @since 0.4.0
     */
    default I transform(I item, GuiViewer viewer) {
        return item;
    }

    /**
     * Builds the menu that shows a window. A platform whose menus need more than {@link GuiMenu} provides, such as a
     * view for its own events, subclasses it here.
     *
     * @param containerId the container id of the menu
     * @param player      the player that sees the menu
     * @param sessions    the sessions that own the menu
     * @param window      the window the menu shows
     *
     * @return the new menu
     *
     * @since 0.4.0
     */
    GuiMenu<I> menu(int containerId, ServerPlayer player, GuiSessions<I> sessions, Window<I> window);

    /**
     * Opens a menu for the player. Whether the current screen closes first is up to the platform. The platform must
     * call {@link MenuProvider#createMenu} before {@link MenuProvider#getDisplayName()}, as vanilla does, because the
     * title is rendered by the first.
     *
     * @param player   the player
     * @param provider the provider of the menu
     *
     * @return the container id of the new menu, or empty when no menu was opened
     *
     * @since 0.4.0
     */
    OptionalInt open(ServerPlayer player, MenuProvider provider);

}
