/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.text.Component;

import java.util.List;
import java.util.function.Function;

/**
 * One part of an item's lore. Lore is given as a list of these, and {@link LoreLayout} turns them into lines.
 *
 * @since 0.4.0
 */
public sealed interface LoreComponent {

    /**
     * A single line of text.
     *
     * @param text the text of the line
     *
     * @since 0.4.0
     */
    record Line(Component text) implements LoreComponent {}

    /**
     * An empty line.
     *
     * @since 0.4.0
     */
    record Spacer() implements LoreComponent {}

    /**
     * A title line followed by its children. The section is left out when it has no lines.
     *
     * @param title    the title of the section
     * @param children the parts of the section
     *
     * @since 0.4.0
     */
    record Section(Component title, List<LoreComponent> children) implements LoreComponent {

        /**
         * @since 0.4.0
         */
        public Section {
            children = List.copyOf(children);
        }
    }

    /**
     * Icons with their values, placed a fixed number of icons per line.
     *
     * @param icons   the icons to show
     * @param perLine the number of icons on one line
     *
     * @since 0.4.0
     */
    record Icons(List<Icon> icons, int perLine) implements LoreComponent {

        /**
         * @since 0.4.0
         */
        public Icons {
            icons = List.copyOf(icons);
            if (perLine < 1) throw new IllegalArgumentException("Icons per line must be positive: " + perLine);
        }
    }

    /**
     * One icon and the value shown after it.
     *
     * @param icon  the icon
     * @param value the value
     *
     * @since 0.4.0
     */
    record Icon(Component icon, Component value) {}

    /**
     * The open end of the set: lore that depends on the viewer, the value or the stack resolves to other components.
     *
     * @param resolver the function that resolves the components for one context
     *
     * @since 0.4.0
     */
    record Dynamic(Function<LoreContext, List<LoreComponent>> resolver) implements LoreComponent {}
}
