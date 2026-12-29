/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import java.util.Locale;
import java.util.UUID;

/**
 * The entity that looks at a window, such as a player.
 *
 * @since 0.4.0
 */
public interface GuiViewer {

    /**
     * @return the unique id of the viewer
     *
     * @since 0.4.0
     */
    UUID uuid();

    /**
     * @return the locale the viewer uses
     *
     * @since 0.4.0
     */
    Locale locale();

    /**
     * Returns the viewer as a platform type, such as a player.
     *
     * @param type the platform type
     * @param <P>  the platform type
     *
     * @return the viewer as the platform type
     *
     * @throws ClassCastException if the viewer is not of that type
     *
     * @since 0.4.0
     */
    <P> P as(Class<P> type);

}
