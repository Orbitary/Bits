/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import net.kyori.adventure.key.Key;
import org.bukkit.inventory.ItemStack;
import xyz.orbitary.bits.module.item.ItemValue;
import xyz.orbitary.bits.module.item.StackValue;
import xyz.orbitary.bits.wrapper.type.TypeSignature;

/**
 * A value of a Paper item that also changes the new stack, such as a component. Set it on a definition like any value,
 * and the change is applied when the stack is built.
 *
 * @param <T> the value type
 *
 * @since 0.4.0
 */
public abstract class PaperItemValue<T> extends ItemValue<T> implements StackValue<ItemStack, T> {

    /**
     * @param key          the unique key of the value
     * @param type         the class of the value
     * @param defaultValue the value when neither the stack nor the definition sets it
     *
     * @since 0.4.0
     */
    @SuppressWarnings("unchecked")
    protected PaperItemValue(Key key, Class<T> type, T defaultValue) {
        super(key, (TypeSignature<T>) TypeSignature.of(type), defaultValue);
    }
}
