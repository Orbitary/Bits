/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A layer of slots in a window. Children lie on top of their parent, and a later child lies on top of an earlier one.
 * Changing a layer marks its window dirty, and the window renders the full frame on its next tick.
 *
 * @param <I> the platform item type
 *
 * @since 0.4.0
 */
public final class GuiLayer<I> {
    private final Map<GuiSlot, LiveGuiItem<I>> items = new HashMap<>();
    private final List<GuiLayer<I>> children = new ArrayList<>();
    private final List<Runnable> unsubscribers = new ArrayList<>();
    private final Runnable notifier;
    private volatile @Nullable GuiLayer<I> parent;
    private @Nullable Runnable refresher;

    private GuiLayer(Runnable notifier) {
        this.notifier = notifier;
    }

    /**
     * @param <I> the platform item type
     *
     * @return an empty layer that is not yet part of a window
     *
     * @since 0.4.0
     */
    public static <I> GuiLayer<I> empty() {
        return new GuiLayer<>(() -> {});
    }

    static <I> GuiLayer<I> root(Runnable notifier) {
        return new GuiLayer<>(notifier);
    }

    /**
     * Places a new live instance of the item in the slot, or clears the slot when the item is null.
     *
     * @param slot the slot
     * @param item the item definition, or null
     *
     * @return this layer
     *
     * @since 0.4.0
     */
    public GuiLayer<I> setItem(GuiSlot slot, @Nullable GuiItem<I> item) {
        return setLiveItem(slot, item == null ? null : item.createInstance());
    }

    /**
     * Places a live item in the slot, or clears the slot when the item is null. The same live item may be placed in
     * several layers.
     *
     * @param slot the slot
     * @param item the live item, or null
     *
     * @return this layer
     *
     * @since 0.4.0
     */
    public GuiLayer<I> setLiveItem(GuiSlot slot, @Nullable LiveGuiItem<I> item) {
        if (item == null) {
            items.remove(slot);
        } else {
            items.put(slot, item);
        }
        markDirty();
        return this;
    }

    /**
     * Adds a child layer on top of the existing children.
     *
     * @param child the layer, which must not already be part of another layer
     *
     * @return this layer
     *
     * @since 0.4.0
     */
    public GuiLayer<I> addChild(GuiLayer<I> child) {
        children.add(child);
        child.parent = this;
        markDirty();
        return this;
    }

    /**
     * Removes a child layer and disposes it, so its property listeners end. A removed layer must not be added again.
     *
     * @param child the child layer
     *
     * @return this layer
     *
     * @since 0.4.0
     */
    public GuiLayer<I> removeChild(GuiLayer<I> child) {
        if (children.remove(child)) {
            child.parent = null;
            child.dispose();
            markDirty();
        }
        return this;
    }

    /**
     * Marks this layer dirty when the property changes. The listener lasts until the window ends.
     *
     * @param property the property
     *
     * @return this layer
     *
     * @since 0.4.0
     */
    public GuiLayer<I> depend(GuiProperty<?> property) {
        dependOn(property);
        return this;
    }

    /**
     * Marks the window of this layer dirty, so it renders on its next tick. Safe from any thread.
     *
     * @since 0.4.0
     */
    public void markDirty() {
        if (parent != null) {
            parent.markDirty();
        } else {
            notifier.run();
        }
    }

    private <T> void dependOn(GuiProperty<T> property) {
        Consumer<T> listener = _ -> markDirty();
        property.subscribe(listener);
        unsubscribers.add(() -> property.unsubscribe(listener));
    }

    void refreshWith(Runnable refresher) {
        this.refresher = refresher;
    }

    void refresh() {
        if (refresher != null) refresher.run();
        children.forEach(GuiLayer::refresh);
    }

    void replaceItems(Map<GuiSlot, LiveGuiItem<I>> content) {
        items.clear();
        items.putAll(content);
    }

    void collect(Map<GuiSlot, LiveGuiItem<I>> into) {
        into.putAll(items);
        children.forEach(child -> child.collect(into));
    }

    void dispose() {
        children.forEach(GuiLayer::dispose);
        children.clear();
        unsubscribers.forEach(Runnable::run);
        unsubscribers.clear();
        items.clear();
        refresher = null;
    }

}
