/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util.component;

import net.kyori.adventure.text.Component;


/**
 * A text component with an associated offset.
 *
 * @param component the component
 * @param offset    the offset applied to the component
 *
 * @since 0.3.0
 */
public record OffsetComponent(
  Component component,
  Offset offset
) {
    /**
     * Creates an offset component.
     *
     * @param component the component
     * @param offset    the offset applied to the component
     *
     * @return the offset component
     *
     * @since 0.3.0
     */
    public static OffsetComponent of(Component component, Offset offset) {
        return new OffsetComponent(component, offset);
    }

    /**
     * Creates an offset component with no offset.
     *
     * @param component the component
     *
     * @return the offset component
     *
     * @since 0.3.0
     */
    public static OffsetComponent of(Component component) {
        return new OffsetComponent(component, Offset.ZERO);
    }

}
