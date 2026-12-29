/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util.component;


/**
 * Represents a 2D text offset.
 *
 * @param x the right-horizontal offset, positive is right
 * @param y the down-vertical offset, positive is down
 *
 * @since 0.3.0
 */
public record Offset(
  int x,
  int y
) {
    public static final Offset ZERO = new Offset(0, 0);

    /**
     * Creates an offset.
     *
     * @param x the right-horizontal offset, positive is right
     * @param y the down-vertical offset, positive is down
     *
     * @return the offset
     *
     * @since 0.3.0
     */
    public static Offset of(int x, int y) {
        return new Offset(x, y);
    }

    /**
     * Adds another offset to this one.
     *
     * @param other the offset to add
     *
     * @return the sum of both offsets
     *
     * @since 0.3.0
     */
    public Offset add(Offset other) {
        return new Offset(this.x + other.x, this.y + other.y);
    }

}
