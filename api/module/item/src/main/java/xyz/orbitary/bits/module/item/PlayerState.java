/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * A value that each player has for one custom item. It starts on the first read, and is cleared when the player leaves
 * or when the item is refreshed. Create it with {@code playerState} in a custom item.
 *
 * @param <V> the value type
 *
 * @since 0.4.0
 */
public final class PlayerState<V> implements ItemState {
    private final Supplier<V> initial;
    private final Map<UUID, V> values = new ConcurrentHashMap<>();

    PlayerState(Supplier<V> initial) {
        this.initial = initial;
    }

    /**
     * @param player the player
     *
     * @return the player's value, created from the initial supplier on the first read
     *
     * @since 0.4.0
     */
    public V get(UUID player) {
        return values.computeIfAbsent(player, _ -> initial.get());
    }

    /**
     * @param context the use of the item, whose holder is the player
     *
     * @return the player's value, created from the initial supplier on the first read
     *
     * @since 0.4.0
     */
    public V get(ItemContext context) {
        return get(context.holder());
    }

    /**
     * @param player the player
     * @param value  the new value
     *
     * @since 0.4.0
     */
    public void set(UUID player, V value) {
        values.put(player, value);
    }

    /**
     * @param context the use of the item, whose holder is the player
     * @param value   the new value
     *
     * @since 0.4.0
     */
    public void set(ItemContext context, V value) {
        set(context.holder(), value);
    }

    /**
     * @param player the player whose value is dropped
     *
     * @since 0.4.0
     */
    @Override
    public void clear(UUID player) {
        values.remove(player);
    }

    /**
     * Drops every player's value.
     *
     * @since 0.4.0
     */
    @Override
    public void clearAll() {
        values.clear();
    }
}
