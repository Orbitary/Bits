/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Binds a custom item to an ID. The value is either a bare ID, which takes the namespace of the platform module,
 * or a full key such as {@code namespace:banana}.
 *
 * @since 0.4.0
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.FIELD})
public @interface ItemInfo {

    /**
     * @return the ID of the item
     *
     * @since 0.4.0
     */
    String value();
}
