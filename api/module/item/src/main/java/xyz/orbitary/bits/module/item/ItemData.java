/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The values saved on one stack, keyed by value key. Each value is JSON text.
 * Data steps change it, so it is mutable.
 *
 * @since 0.4.0
 */
public final class ItemData {
    private final Map<Key, String> entries;

    private ItemData(Map<Key, String> entries) {
        this.entries = new LinkedHashMap<>(entries);
    }

    /**
     * @param entries the saved values, each as JSON text
     *
     * @return the data that holds a copy of these values
     *
     * @since 0.4.0
     */
    public static ItemData of(Map<Key, String> entries) {
        return new ItemData(entries);
    }

    /**
     * @param key the key of the value
     *
     * @return the JSON text of the value, if it is saved
     *
     * @since 0.4.0
     */
    public Optional<String> get(Key key) {
        return Optional.ofNullable(entries.get(key));
    }

    /**
     * @param key  the key of the value
     * @param json the JSON text of the value
     *
     * @since 0.4.0
     */
    public void put(Key key, String json) {
        entries.put(key, json);
    }

    /**
     * @param key the key of the value to remove
     *
     * @since 0.4.0
     */
    public void remove(Key key) {
        entries.remove(key);
    }

    /**
     * @return a read-only view of the saved values
     *
     * @since 0.4.0
     */
    public Map<Key, String> asMap() {
        return Collections.unmodifiableMap(entries);
    }
}
