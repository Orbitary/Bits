/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import net.kyori.adventure.key.Key;
import net.minecraft.world.item.ItemStack;
import xyz.orbitary.bits.module.item.ItemValue;
import xyz.orbitary.bits.module.item.StackValue;
import xyz.orbitary.bits.wrapper.type.TypeSignature;

/**
 * A value that a definition can set and that also changes the vanilla stack it is built into.
 *
 * @param <T> the value type
 *
 * @since 0.4.0
 */
public abstract class FabricItemValue<T> extends ItemValue<T> implements StackValue<ItemStack, T> {

    /**
     * @param key          the key that the value is saved under
     * @param type         the type of the value
     * @param defaultValue the value when nothing is set
     *
     * @since 0.4.0
     */
    @SuppressWarnings("unchecked")
    protected FabricItemValue(Key key, Class<T> type, T defaultValue) {
        super(key, (TypeSignature<T>) TypeSignature.of(type), defaultValue);
    }

}
