/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

/**
 * A value that also changes the stack it is applied to, such as a food value that sets a component.
 *
 * @param <S> the platform stack type
 * @param <T> the value type
 *
 * @since 0.4.0
 */
public interface StackValue<S, T> {

    /**
     * @param stack the stack to change
     * @param value the value to apply
     *
     * @since 0.4.0
     */
    void apply(S stack, T value);
}
