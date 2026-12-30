/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import com.google.common.hash.HashCode;
import com.mojang.serialization.DynamicOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.HashOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class ItemFingerprint {
    private static final String ROOT = "bits_item";

    private ItemFingerprint() {}

    /**
     * Hashes the base item and component patch of a freshly built stack, leaving out the Bits root of its custom data.
     *
     * @param built the stack built from a definition, left unchanged
     * @param registries the registries used to encode the components
     * @return a hash that changes with the built stack and not with the order its components were set in
     * @since 0.4.0
     */
    public static int of(ItemStack built, RegistryAccess registries) {
        ItemStack stripped = built.copyWithCount(1);
        CustomData.update(DataComponents.CUSTOM_DATA, stripped, tag -> tag.remove(ROOT));
        DynamicOps<HashCode> ops = registries.createSerializationContext(HashOps.CRC32C_INSTANCE);
        return ItemStack.CODEC.encodeStart(ops, stripped).getOrThrow(IllegalArgumentException::new).asInt();
    }
}
