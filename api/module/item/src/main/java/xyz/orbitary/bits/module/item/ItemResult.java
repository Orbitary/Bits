/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

/**
 * The outcome of an action. {@link #PASS} lets the next handler run, {@link #SUCCESS} and {@link #FAIL} stop the dispatch.
 *
 * @since 0.4.0
 */
public enum ItemResult {

    /**
     * The action did not apply, or finished without a decision.
     *
     * @since 0.4.0
     */
    PASS,

    /**
     * The action worked. The caller blocks vanilla for click triggers.
     *
     * @since 0.4.0
     */
    SUCCESS,

    /**
     * The action was refused. The caller blocks vanilla.
     *
     * @since 0.4.0
     */
    FAIL
}
