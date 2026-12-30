/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.UUID;

/**
 * What a handler knows about one use of an item. Platforms implement it and add typed access, such as the player.
 *
 * @since 0.4.0
 */
public interface ItemContext {

    /**
     * @return the item that was used
     *
     * @since 0.4.0
     */
    CustomItem<?> item();

    /**
     * @return the slot where the item is held or worn
     *
     * @since 0.4.0
     */
    ItemSlot slot();

    /**
     * @return the ID of the entity that holds the item
     *
     * @since 0.4.0
     */
    UUID holder();

    /**
     * @return whether the item's cooldown group is busy, by vanilla or by a reservation in this tick
     *
     * @since 0.4.0
     */
    boolean onCooldown();

    /**
     * Starts a cooldown for the item's cooldown group.
     *
     * @param duration the length of the cooldown, or {@code null} for the item's own cooldown
     *
     * @since 0.4.0
     */
    void startCooldown(@Nullable Duration duration);

    /**
     * @param amount the number of items to take
     *
     * @return whether the holder has at least this many items in the stack
     *
     * @since 0.4.0
     */
    boolean canConsume(int amount);

    /**
     * Takes items from the stack. Creative players are consumed too.
     *
     * @param amount the number of items to take
     *
     * @since 0.4.0
     */
    void consume(int amount);
}
