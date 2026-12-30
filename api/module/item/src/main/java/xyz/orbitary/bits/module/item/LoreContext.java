/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import java.util.Locale;
import java.util.UUID;

/**
 * What lore may read while it is shown: the viewer, the value and the stack.
 *
 * @since 0.4.0
 */
public interface LoreContext {

    /**
     * @return the viewer that the lore is shown to
     *
     * @since 0.4.0
     */
    UUID viewer();

    /**
     * @return the language of the viewer
     *
     * @since 0.4.0
     */
    Locale locale();

    /**
     * @return the number of items in the stack
     *
     * @since 0.4.0
     */
    int amount();

    /**
     * @param value the value to read
     * @param <T>   the value type
     *
     * @return the stack's value, else the definition's, else the default
     *
     * @since 0.4.0
     */
    <T> T get(ItemValue<T> value);

    /**
     * @param type the platform stack type
     * @param <S>  the platform stack type
     *
     * @return the stack as the platform type
     *
     * @since 0.4.0
     */
    <S> S stack(Class<S> type);
}
