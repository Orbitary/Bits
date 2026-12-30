/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;

import java.time.Duration;

/**
 * The values that every platform understands for custom items.
 *
 * @since 0.4.0
 */
public final class ItemValues {

    private ItemValues() {}

    /**
     * The cooldown that a use of the item starts when the handler does not give its own duration.
     *
     * @since 0.4.0
     */
    public static final ItemValue<Duration> COOLDOWN = ItemValue.of(Key.key("bits", "cooldown"), Duration.class, Duration.ZERO);
}
