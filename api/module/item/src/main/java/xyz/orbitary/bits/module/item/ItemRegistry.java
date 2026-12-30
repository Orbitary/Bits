/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;
import xyz.orbitary.bits.log.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The custom items of one platform, keyed by ID. Items are registered at startup, after which the registry is only
 * read, so any thread may read it.
 *
 * @param <D> the platform definition type
 *
 * @since 0.4.0
 */
public final class ItemRegistry<D extends ItemDefinition<D>> {
    private final String namespace;
    private final Map<Key, CustomItem<D>> items = new LinkedHashMap<>();
    private final Map<Class<?>, Key> classIds = new HashMap<>();
    private final Map<Key, Key> replacements = new HashMap<>();
    private final List<Failure> failures = new ArrayList<>();

    /**
     * @param namespace the namespace of bare IDs, so {@code @ItemInfo("banana")} becomes {@code namespace:banana}
     *
     * @since 0.4.0
     */
    public ItemRegistry(String namespace) {
        this.namespace = namespace;
    }

    /**
     * Finds the {@link ItemInfo} classes and static fields of a package, and registers the items they declare. An item
     * that fails is logged and skipped, and the others still register.
     * Only public classes and public fields are found.
     *
     * @param packageName the package to scan, including its subpackages
     *
     * @since 0.4.0
     */
    public void scan(String packageName) {
        ItemScanner.scan(this, packageName);
    }

    /**
     * Registers an item under an ID. When the ID is taken, the first item is kept and the later one is logged and skipped.
     *
     * @param id   the ID of the item
     * @param item the item
     *
     * @throws IllegalStateException when the item is already registered under another ID
     *
     * @since 0.4.0
     */
    public void register(Key id, CustomItem<D> item) {
        add(id, item, item.getClass().getName(), false);
    }

    /**
     * @param id the ID of the item
     *
     * @return the item registered under the ID, if any. The ID is not followed through {@link #replacedBy}.
     *
     * @since 0.4.0
     */
    public Optional<CustomItem<D>> item(Key id) {
        return Optional.ofNullable(items.get(id));
    }

    /**
     * @param type the class of the item, which must be declared with {@link ItemInfo} on the class itself
     * @param <T>  the item type
     *
     * @return the item of that class, if it was registered through its class annotation
     *
     * @since 0.4.0
     */
    public <T extends CustomItem<D>> Optional<T> item(Class<T> type) {
        Key id = classIds.get(type);
        return id == null ? Optional.empty() : Optional.ofNullable(type.cast(items.get(id)));
    }

    /**
     * @return every registered item, in registration order
     *
     * @since 0.4.0
     */
    public List<CustomItem<D>> items() {
        return List.copyOf(items.values());
    }

    /**
     * @return the items that could not be registered, in the order they failed
     *
     * @since 0.4.0
     */
    public List<Failure> failures() {
        return List.copyOf(failures);
    }

    /**
     * Records that an ID was replaced by a new one, so stacks with the old ID follow the new one.
     *
     * @param oldId the ID that is no longer used
     * @param newId the ID that replaces it
     *
     * @throws IllegalArgumentException when the old ID is already replaced, or when the replacement would make a cycle
     *
     * @since 0.4.0
     */
    public void replacedBy(Key oldId, Key newId) {
        if (resolve(newId).equals(oldId)) {
            throw new IllegalArgumentException("Replacing " + oldId + " with " + newId + " makes a cycle");
        }
        if (replacements.containsKey(oldId)) {
            throw new IllegalArgumentException(oldId + " is already replaced by " + replacements.get(oldId));
        }
        replacements.put(oldId, newId);
    }

    /**
     * @param id an ID, which may have been replaced
     *
     * @return the ID at the end of the replacement chain, or the same ID when it was never replaced
     *
     * @since 0.4.0
     */
    public Key resolve(Key id) {
        Key current = id;
        while (replacements.containsKey(current)) {
            current = replacements.get(current);
        }
        return current;
    }

    void fail(String source, Throwable cause) {
        failures.add(new Failure(source, cause));
        Logger.exception("Failed to register custom item from " + source, cause);
    }

    Key key(String id) {
        return id.contains(":") ? Key.key(id) : Key.key(namespace, id);
    }

    void add(Key id, CustomItem<D> item, String source, boolean classAnnotated) {
        CustomItem<D> existing = items.get(id);
        if (existing != null) {
            Logger.warn("Duplicate item ID " + id + " from " + source + ": keeping " + existing.getClass().getName() + " and skipping " + item.getClass().getName());
            return;
        }
        item.bind(id);
        items.put(id, item);
        if (classAnnotated) classIds.put(item.getClass(), id);
        ItemScanner.checkDefine(item.getClass(), source);
    }

    /**
     * An item that could not be registered.
     *
     * @param source the class or field that declares the item
     * @param cause  why the item failed
     *
     * @since 0.4.0
     */
    public record Failure(String source, Throwable cause) {}
}
