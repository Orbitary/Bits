/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;
import xyz.orbitary.bits.wrapper.type.TypeSignature;

import java.util.List;

/**
 * A named value of an item, such as a food amount or a level. A definition sets it, and a stack can override it.
 * Subclasses describe how the value reads and shows, through {@link #merge}, {@link #lore} and {@link #loreOrder}.
 *
 * @param <T> the value type
 *
 * @since 0.4.0
 */
public class ItemValue<T> {
    private final Key key;
    private final TypeSignature<T> type;
    private final T defaultValue;

    protected ItemValue(Key key, TypeSignature<T> type, T defaultValue) {
        this.key = key;
        this.type = type;
        this.defaultValue = defaultValue;
    }

    /**
     * @param key          the unique key of the value
     * @param type         the class of the value
     * @param defaultValue the value when neither the stack nor the definition sets it
     * @param <T>          the value type
     *
     * @return the value
     *
     * @since 0.4.0
     */
    @SuppressWarnings("unchecked")
    public static <T> ItemValue<T> of(Key key, Class<T> type, T defaultValue) {
        return new ItemValue<>(key, (TypeSignature<T>) TypeSignature.of(type), defaultValue);
    }

    /**
     * @param key          the unique key of the value
     * @param type         the full type of the value, including generic arguments
     * @param defaultValue the value when neither the stack nor the definition sets it
     * @param <T>          the value type
     *
     * @return the value
     *
     * @since 0.4.0
     */
    public static <T> ItemValue<T> of(Key key, TypeSignature<T> type, T defaultValue) {
        return new ItemValue<>(key, type, defaultValue);
    }

    /**
     * @return the unique key of the value
     *
     * @since 0.4.0
     */
    public final Key key() {
        return key;
    }

    /**
     * @return the full type of the value
     *
     * @since 0.4.0
     */
    public final TypeSignature<T> type() {
        return type;
    }

    /**
     * @return the value when neither the stack nor the definition sets it
     *
     * @since 0.4.0
     */
    public final T defaultValue() {
        return defaultValue;
    }

    /**
     * Combines a value that a parent definition set with one that a child adds. The added value wins by default.
     *
     * @param inherited the value that was set before
     * @param added     the value that was added
     *
     * @return the combined value
     *
     * @since 0.4.0
     */
    protected T merge(T inherited, T added) {
        return added;
    }

    /**
     * @param value   the value to describe
     * @param context the viewer and the stack
     *
     * @return the lore that the value adds, empty by default
     *
     * @since 0.4.0
     */
    protected List<LoreComponent> lore(T value, LoreContext context) {
        return List.of();
    }

    /**
     * @return the position of this value's lore, where a higher number is further up
     *
     * @since 0.4.0
     */
    protected int loreOrder() {
        return 0;
    }
}
