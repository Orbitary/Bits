/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;

import java.util.List;

/**
 * A kind of use that a platform reports, such as a right click on a block. Handlers for a parent trigger also run for
 * its children, so a block click that is not handled falls back to the plain click.
 *
 * @param key           the unique key of the trigger
 * @param context       the context class that handlers receive
 * @param claimsVanilla whether the platform blocks vanilla for this trigger when a handler exists
 * @param parents       the triggers whose handlers also run for this one
 * @param <C>           the context type
 *
 * @since 0.4.0
 */
public record Trigger<C extends ItemContext>(Key key, Class<C> context, boolean claimsVanilla, List<Trigger<? super C>> parents) {

    /**
     * @since 0.4.0
     */
    public Trigger {
        parents = List.copyOf(parents);
    }
}
