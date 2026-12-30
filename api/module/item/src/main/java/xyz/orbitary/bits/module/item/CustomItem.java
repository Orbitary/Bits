/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A custom item: a vanilla stack with data, behaviour and a definition. Subclasses describe the item in
 * {@link #define}. A template class gives its children the shared behaviour, and each child keeps its own state.
 *
 * @param <D> the platform definition type
 *
 * @since 0.4.0
 */
public abstract class CustomItem<D extends ItemDefinition<D>> {
    private final List<ItemState> states = new ArrayList<>();
    private final List<HeldState<?>> heldStates = new ArrayList<>();
    private volatile @Nullable Key id;

    /**
     * @return the ID that the item was registered with
     *
     * @throws IllegalStateException when the item is not registered
     *
     * @since 0.4.0
     */
    public final Key id() {
        Key current = id;
        if (current == null) throw new IllegalStateException("The item is not registered: " + getClass().getName());
        return current;
    }

    /**
     * Fills in the definition of this item. Call {@code super.define} first when a parent class is a template.
     *
     * @param item the definition to fill in
     *
     * @since 0.4.0
     */
    protected abstract void define(D item);

    /**
     * Runs {@link #define} on a definition, which the platform builds for this item.
     *
     * @param definition the definition to fill in
     *
     * @since 0.4.0
     */
    public final void defineOn(D definition) {
        define(definition);
    }

    /**
     * Drops every state of this item, so the next read starts again. Call {@code super.refresh} when you override it.
     *
     * @since 0.4.0
     */
    public void refresh() {
        for (ItemState state : states) {
            state.clearAll();
        }
    }

    /**
     * Drops the state of one player, for example when the player leaves.
     *
     * @param player the player whose state is dropped
     *
     * @since 0.4.0
     */
    public final void clearPlayer(UUID player) {
        for (ItemState state : states) {
            state.clear(player);
        }
    }

    /**
     * Ends the held values of one slot of one player, for example when the item leaves the slot.
     *
     * @param player the player who held the item
     * @param slot   the slot that the item left
     *
     * @since 0.4.0
     */
    public final void endHeld(UUID player, ItemSlot slot) {
        for (HeldState<?> state : heldStates) {
            state.end(player, slot);
        }
    }

    /**
     * Ends every held value of one player, for example when the player dies.
     *
     * @param player the player whose held values end
     *
     * @since 0.4.0
     */
    public final void endHeld(UUID player) {
        for (HeldState<?> state : heldStates) {
            state.clear(player);
        }
    }

    /**
     * @param initial the value of a player who has none yet
     * @param <V>     the value type
     *
     * @return a state that holds one value per player, cleared on quit and on {@link #refresh}
     *
     * @since 0.4.0
     */
    protected final <V> PlayerState<V> playerState(Supplier<V> initial) {
        PlayerState<V> state = new PlayerState<>(initial);
        states.add(state);
        return state;
    }

    /**
     * @param initial the value of a player who has none yet for this slot
     * @param onEnd   the action that runs once when the value ends
     * @param <V>     the value type
     *
     * @return a state that holds one value per player and slot, ended when the item leaves the slot, on quit, on death and on {@link #refresh}
     *
     * @since 0.4.0
     */
    protected final <V> HeldState<V> heldState(Supplier<V> initial, Consumer<V> onEnd) {
        HeldState<V> state = new HeldState<>(initial, onEnd);
        states.add(state);
        heldStates.add(state);
        return state;
    }

    final void bind(Key id) {
        if (this.id != null) throw new IllegalStateException("The item is already registered as " + this.id);
        this.id = id;
    }
}
