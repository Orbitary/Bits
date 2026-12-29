/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import net.kyori.adventure.text.Component;
import xyz.orbitary.bits.util.component.Offset;
import xyz.orbitary.bits.util.component.Offsets;

/**
 * A glyph in the window title, drawn at a pixel offset. Background and foreground glyphs use the offset from the
 * title origin. Item glyphs add the slot position to it.
 *
 * @param component the glyph
 * @param offset    the position in pixels
 *
 * @since 0.4.0
 */
public record GuiComponent(
  Component component,
  Offset offset
) {

    Component place(GuiText text, Offset origin) {
        Offset at = origin.add(offset);
        Component glyph = Component.empty()
          .append(Offsets.comp(at.x()))
          .append(text.offsetY(component, at.y()));
        return Offsets.zeroWidth(glyph, at.x() + text.width(component));
    }

}
