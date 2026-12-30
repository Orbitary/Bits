/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.Set;

public final class ItemUpdater {
    private static final Set<DataComponentType<?>> KEPT = Set.of(
        DataComponents.CUSTOM_NAME,
        DataComponents.REPAIR_COST,
        DataComponents.CONTAINER,
        DataComponents.BUNDLE_CONTENTS,
        DataComponents.CHARGED_PROJECTILES
    );

    private ItemUpdater() {}

    /**
     * Builds the stack that replaces a stored one after its definition changed.
     * The count, damage, custom name, repair cost, container, bundle and charged projectile contents are taken from the stored stack.
     * The enchantments of both stacks are merged, keeping the highest level. The types in {@code kept} are taken from the stored stack when it has them.
     * Everything else comes from the built stack.
     *
     * @param old the stored stack, left unchanged
     * @param built a fresh stack from the current definition, left unchanged
     * @param data the complete custom data of the result, written as given, or {@code null} for none
     * @param kept further component types copied from the stored stack when it has them
     * @return the rebuilt stack, or empty when the stored count exceeds the built stack's maximum stack size and the update must wait
     * @since 0.4.0
     */
    public static Optional<ItemStack> rebuild(ItemStack old, ItemStack built, @Nullable CompoundTag data, Set<DataComponentType<?>> kept) {
        if (old.getCount() > built.getMaxStackSize()) return Optional.empty();
        var result = built.copy();
        for (var type : KEPT) copy(old, result, type);
        for (var type : kept) copy(old, result, type);
        mergeEnchantments(old, result, DataComponents.ENCHANTMENTS);
        mergeEnchantments(old, result, DataComponents.STORED_ENCHANTMENTS);
        if (result.isDamageableItem() && old.has(DataComponents.DAMAGE)) {
            result.set(DataComponents.DAMAGE, Math.min(old.getOrDefault(DataComponents.DAMAGE, 0), result.getMaxDamage() - 1));
        }
        result.setCount(old.getCount());
        CustomData.set(DataComponents.CUSTOM_DATA, result, data == null ? new CompoundTag() : data);
        return Optional.of(result);
    }

    private static <T> void copy(ItemStack from, ItemStack to, DataComponentType<T> type) {
        var value = from.get(type);
        if (value != null) to.set(type, value);
    }

    private static void mergeEnchantments(ItemStack old, ItemStack result, DataComponentType<ItemEnchantments> type) {
        var stored = old.get(type);
        if (stored == null) return;
        var merged = new ItemEnchantments.Mutable(result.getOrDefault(type, ItemEnchantments.EMPTY));
        for (var entry : stored.entrySet()) merged.upgrade(entry.getKey(), entry.getIntValue());
        result.set(type, merged.toImmutable());
    }
}
