/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

/**
 * The place where a custom item is held or worn. {@link #NONE} is used when the item is not in a slot of the holder.
 *
 * @since 0.4.0
 */
public enum ItemSlot {
    MAIN_HAND,
    OFF_HAND,
    HEAD,
    CHEST,
    LEGS,
    FEET,
    BODY,
    NONE
}
