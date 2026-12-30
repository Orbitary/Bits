/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.kyori.adventure.key.Key;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.module.item.ItemData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The saved identity of a custom stack, stored under the {@code bits_item} root of its custom data.
 * Other roots of the custom data are left as they are.
 *
 * @since 0.4.0
 */
public record ItemTag(Key id, int hash, int version, ItemData data) {
    private static final String ROOT = "bits_item";
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    /**
     * @param stack the stack to read
     *
     * @return the saved identity, or nothing when the stack has none or its tag is malformed
     *
     * @since 0.4.0
     */
    public static Optional<ItemTag> read(ItemStack stack) {
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null) return Optional.empty();
        CompoundTag root = custom.copyTag();
        if (!root.contains(ROOT)) return Optional.empty();
        Optional<ItemTag> parsed = root.getCompound(ROOT).flatMap(ItemTag::parse);
        if (parsed.isEmpty()) report(root.get(ROOT));
        return parsed;
    }

    /**
     * Stores this identity on the stack, replacing an earlier one and keeping the other roots.
     *
     * @param stack the stack to change
     *
     * @since 0.4.0
     */
    public void write(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id.asString());
        tag.putInt("hash", hash);
        tag.putInt("version", version);
        CompoundTag values = new CompoundTag();
        data.asMap().forEach((key, json) -> values.putString(key.asString(), json));
        tag.put("data", values);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(ROOT, tag));
    }

    /**
     * Removes the saved identity from the stack. The custom data component goes when nothing is left in it.
     *
     * @param stack the stack to change
     *
     * @since 0.4.0
     */
    public static void clear(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.remove(ROOT));
    }

    private static Optional<ItemTag> parse(CompoundTag tag) {
        Optional<String> id = tag.getString("id");
        Optional<Integer> hash = tag.getInt("hash");
        Optional<Integer> version = tag.getInt("version");
        Optional<CompoundTag> values = tag.getCompound("data");
        if (id.isEmpty() || !Key.parseable(id.get()) || hash.isEmpty() || version.isEmpty() || values.isEmpty()) return Optional.empty();
        Map<Key, String> entries = new LinkedHashMap<>();
        for (String key : values.get().keySet()) {
            Optional<String> json = values.get().getString(key);
            if (json.isEmpty() || !Key.parseable(key)) return Optional.empty();
            entries.put(Key.key(key), json.get());
        }
        return Optional.of(new ItemTag(Key.key(id.get()), hash.get(), version.get(), ItemData.of(entries)));
    }

    private static void report(@Nullable Tag raw) {
        String text = String.valueOf(raw);
        if (REPORTED.add(text)) Logger.warn("Ignoring malformed " + ROOT + " tag: " + text);
    }
}
