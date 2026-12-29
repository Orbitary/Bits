/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * A value that windows observe. It may be set from any thread. Listeners run on the thread that sets it, so a
 * window listener only queues its work for the viewer's thread.
 *
 * @param <T> the value type, never null
 *
 * @since 0.4.0
 */
public final class GuiProperty<T> {
    private final Set<Consumer<? super T>> listeners = ConcurrentHashMap.newKeySet();
    private volatile T value;

    private GuiProperty(T value) {
        this.value = Objects.requireNonNull(value, "value");
    }

    /**
     * @param initial the starting value, not null
     * @param <T>     the value type
     *
     * @return the property
     *
     * @since 0.4.0
     */
    public static <T> GuiProperty<T> of(T initial) {
        return new GuiProperty<>(initial);
    }

    /**
     * @return the current value
     *
     * @since 0.4.0
     */
    public T get() {
        return value;
    }

    /**
     * Sets the value and notifies the listeners. Nothing happens when the value is equal to the current one.
     *
     * @param value the new value, not null
     *
     * @since 0.4.0
     */
    public void set(T value) {
        Objects.requireNonNull(value, "value");
        if (Objects.equals(this.value, value)) return;
        this.value = value;
        listeners.forEach(listener -> listener.accept(value));
    }

    /**
     * @param listener the listener to call with each new value
     *
     * @since 0.4.0
     */
    public void subscribe(Consumer<? super T> listener) {
        listeners.add(listener);
    }

    /**
     * @param listener the listener to remove
     *
     * @since 0.4.0
     */
    public void unsubscribe(Consumer<? super T> listener) {
        listeners.remove(listener);
    }

}
