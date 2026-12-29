/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * A slot of a window. Menu slots count from the top left. Player slots count from the hotbar, then the inventory.
 *
 * @param index the slot index, never negative
 * @param type  whether the slot belongs to the menu or to the player
 *
 * @since 0.4.0
 */
public record GuiSlot(
  int index,
  SlotType type
) {

    /**
     * Validates the slot.
     *
     * @throws IllegalArgumentException if the index is negative
     *
     * @since 0.4.0
     */
    public GuiSlot {
        if (index < 0) throw new IllegalArgumentException("Slot index must not be negative: " + index);
        Objects.requireNonNull(type, "type");
    }

    /**
     * Creates a menu slot.
     *
     * @param index the menu slot index
     *
     * @return the slot
     *
     * @since 0.4.0
     */
    public static GuiSlot of(int index) {
        return new GuiSlot(index, SlotType.MENU);
    }

    /**
     * Creates a slot of the given type.
     *
     * @param type  the slot type
     * @param index the slot index
     *
     * @return the slot
     *
     * @since 0.4.0
     */
    public static GuiSlot of(SlotType type, int index) {
        return new GuiSlot(index, type);
    }

    /**
     * Several slots of one inventory, in the order given.
     *
     * @since 0.3.0
     */
    public static List<GuiSlot> many(SlotType type, int... indices) {
        return IntStream.of(indices).mapToObj(index -> new GuiSlot(index, type)).toList();
    }

    /**
     * All 36 slots of the player's inventory.
     *
     * @since 0.3.0
     */
    public static List<GuiSlot> player() {
        return IntStream.range(0, 36).mapToObj(index -> new GuiSlot(index, SlotType.PLAYER)).toList();
    }

}
