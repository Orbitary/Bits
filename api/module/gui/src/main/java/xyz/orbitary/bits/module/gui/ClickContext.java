/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

/**
 * The click that a handler receives.
 *
 * @param clickedItem the live item in the clicked slot
 * @param window      the window that was clicked
 * @param slot        the clicked slot
 * @param clickType   the mouse action
 * @param <I>         the platform item type
 *
 * @since 0.4.0
 */
public record ClickContext<I>(
  LiveGuiItem<I> clickedItem,
  Window<I> window,
  GuiSlot slot,
  ClickType clickType
) {

    /**
     * @return the viewer of the window, which is the clicking entity
     *
     * @since 0.4.0
     */
    public GuiViewer viewer() {
        return window.viewer();
    }

}
