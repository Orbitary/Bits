/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Decides how a stored stack looks to one viewer. The stored stack is never changed.
 *
 * @since 0.4.0
 */
public interface ItemView {
    boolean handles(ItemStack stack);

    /**
     * Everything about the viewer that changes the result, such as the language. Must implement equals.
     */
    Object key(ServerPlayer viewer);

    void decorate(ItemStack copy, ServerPlayer viewer);

    /**
     * Removes what {@link #decorate} added, for stacks a creative client sends back.
     */
    void strip(ItemStack stack);

    default ItemStack render(ItemStack stack, ServerPlayer viewer) {
        if (stack.isEmpty() || !handles(stack)) return stack;
        ItemStack copy = stack.copy();
        decorate(copy, viewer);
        return copy;
    }
}
