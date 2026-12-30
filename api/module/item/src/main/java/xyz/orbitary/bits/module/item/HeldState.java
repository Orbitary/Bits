/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A value that a player has while a custom item is held or worn in one slot, such as a running task. It starts on the
 * first read. It ends when the item leaves the slot, when the player leaves or dies, or when the item is refreshed, and
 * then {@code onEnd} runs once with the value. Create it with {@code heldState} in a custom item.
 *
 * @param <V> the value type
 *
 * @since 0.4.0
 */
public final class HeldState<V> implements ItemState {
    private final Supplier<V> initial;
    private final Consumer<V> onEnd;
    private final Map<Slot, V> values = new ConcurrentHashMap<>();

    HeldState(Supplier<V> initial, Consumer<V> onEnd) {
        this.initial = initial;
        this.onEnd = onEnd;
    }

    /**
     * @param holder the player who holds the item
     * @param slot   the slot where the item is held or worn
     *
     * @return the value, created from the initial supplier on the first read
     *
     * @since 0.4.0
     */
    public V get(UUID holder, ItemSlot slot) {
        return values.computeIfAbsent(new Slot(holder, slot), _ -> initial.get());
    }

    /**
     * @param context the use of the item, whose holder and slot are the key
     *
     * @return the value, created from the initial supplier on the first read
     *
     * @since 0.4.0
     */
    public V get(ItemContext context) {
        return get(context.holder(), context.slot());
    }

    /**
     * @param holder the player who holds the item
     * @param slot   the slot where the item is held or worn
     * @param value  the new value
     *
     * @since 0.4.0
     */
    public void set(UUID holder, ItemSlot slot, V value) {
        values.put(new Slot(holder, slot), value);
    }

    /**
     * @param context the use of the item, whose holder and slot are the key
     * @param value   the new value
     *
     * @since 0.4.0
     */
    public void set(ItemContext context, V value) {
        set(context.holder(), context.slot(), value);
    }

    /**
     * Ends the value of one slot, and runs {@code onEnd} with it when it exists.
     *
     * @param holder the player who holds the item
     * @param slot   the slot that the item left
     *
     * @since 0.4.0
     */
    public void end(UUID holder, ItemSlot slot) {
        @Nullable V ended = values.remove(new Slot(holder, slot));
        if (ended != null) onEnd.accept(ended);
    }

    /**
     * Ends every slot of one player.
     *
     * @param player the player whose slots end
     *
     * @since 0.4.0
     */
    @Override
    public void clear(UUID player) {
        for (Slot key : values.keySet()) {
            if (key.holder().equals(player)) end(key.holder(), key.slot());
        }
    }

    /**
     * Ends every value.
     *
     * @since 0.4.0
     */
    @Override
    public void clearAll() {
        for (Slot key : values.keySet()) {
            end(key.holder(), key.slot());
        }
    }

    private record Slot(UUID holder, ItemSlot slot) {}
}
