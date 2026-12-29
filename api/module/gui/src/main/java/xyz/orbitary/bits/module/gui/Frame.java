/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import net.kyori.adventure.text.Component;

import java.util.List;
import java.util.Map;

/**
 * The full state of a window after a render. Slots that are missing from {@link #items()} are empty.
 *
 * @param items  the item of each slot that has one
 * @param states the state names of each slot that has any, such as {@code locked} or {@code pressed}
 * @param title  the title, which holds the glyphs when the window uses any
 * @param <I>    the platform item type
 *
 * @since 0.4.0
 */
public record Frame<I>(
  Map<GuiSlot, I> items,
  Map<GuiSlot, List<String>> states,
  Component title
) {}
