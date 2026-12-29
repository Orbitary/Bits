/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import net.kyori.adventure.text.Component;

/**
 * The optional glyph hook of a platform. A menu that uses {@link GuiComponent glyphs} needs one.
 * <p>
 * The width of a component must not change after {@link #offsetY(Component, int)}, because the glyph layout depends
 * on it. The resource pack must supply the glyphs of {@link xyz.orbitary.bits.util.component.Offsets}.
 *
 * @since 0.4.0
 */
public interface GuiText {

    /**
     * @param component the component
     *
     * @return the width of the component in pixels
     *
     * @since 0.4.0
     */
    int width(Component component);

    /**
     * @param component the component
     * @param y         the vertical offset in pixels, positive is down
     *
     * @return the component moved down by {@code y} pixels, with the same width
     *
     * @since 0.4.0
     */
    Component offsetY(Component component, int y);

}
