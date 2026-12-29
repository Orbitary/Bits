/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util.component;

import net.kyori.adventure.text.Component;


/**
 * Horizontal text offsets made from private-use space code points.
 * <p>
 * The resource pack must supply the space glyphs. For an integer offset {@code n} the glyph is at code point
 * {@code U+D0000 + n} and advances {@code n} pixels, for {@code n} from {@code -8192} to {@code 8192}, except
 * {@code U+D0000} itself, which is never produced. So the range is {@code U+CE000} to {@code U+D2000}.
 * For a fractional offset {@code n} the glyph is at {@code U+50000 + n} and advances {@code n / 4800} pixels, for
 * {@code n} from {@code -4800} to {@code 4800}, except {@code U+50000}.
 *
 * @since 0.3.0
 */
public final class Offsets {
    private Offsets() {}


    /**
     * The largest offset in pixels accepted by {@link #of(int)} and {@link #comp(int)}, in either direction.
     *
     * @since 0.3.0
     */
    public static final int MAX = 8192;
    private static final int BASE_CODE_POINT = 0xD0000;
    private static final int FRACTIONAL_BASE_CODE_POINT = 0x50000;
    private static final int FRACTIONAL_STEPS = 4800;


    /**
     * Creates a string that moves the following text by the given number of pixels.
     *
     * @param pixels the offset in pixels, negative to move left
     *
     * @return the offset string, or an empty string for zero
     *
     * @throws IllegalArgumentException if the offset is outside {@code [-MAX, MAX]}
     *
     * @since 0.3.0
     */
    public static String of(int pixels) {
        if (pixels < -MAX || pixels > MAX) throw new IllegalArgumentException("Offset must be within [-" + MAX + ", " + MAX + "]: " + pixels);
        return pixels == 0 ? "" : Character.toString(BASE_CODE_POINT + pixels);
    }

    /**
     * Creates a component that moves the following text by the given number of pixels.
     *
     * @param pixels the offset in pixels, negative to move left
     *
     * @return the offset component
     *
     * @throws IllegalArgumentException if the offset is outside {@code [-MAX, MAX]}
     *
     * @since 0.3.0
     */
    public static Component comp(int pixels) {
        return Component.text(of(pixels));
    }

    /**
     * Creates a string that moves the following text by a fraction of a pixel.
     *
     * @param pixels the offset in pixels, rounded to 1/4800 of a pixel
     *
     * @return the offset string, or an empty string when the rounded offset is zero or outside the range
     *
     * @since 0.3.0
     */
    public static String fractional(double pixels) {
        int value = (int) Math.round(pixels * FRACTIONAL_STEPS);
        if (value == 0 || value < -FRACTIONAL_STEPS || value > FRACTIONAL_STEPS) return "";
        return Character.toString(FRACTIONAL_BASE_CODE_POINT + value);
    }

    /**
     * Moves left by one pixel and by 0.04 pixels after each code point, so the glyphs sit closer together.
     *
     * @param value the text to tighten
     *
     * @return the tightened text
     *
     * @since 0.3.0
     */
    public static String noGapFractional(String value) {
        StringBuilder builder = new StringBuilder();
        value.codePoints().forEach(cp -> {
            builder.appendCodePoint(cp);
            builder.append(of(-1));
            builder.append(fractional(-0.04));
        });
        return builder.toString();
    }

    /**
     * Makes a component take up no width, so the text after it starts at the same place.
     * <p>
     * The offset equal to the width is appended after the component, so it sits left-aligned.
     *
     * @param component the component to zero the width of
     * @param width     the width of the component in pixels
     *
     * @return the zero-width component
     *
     * @throws IllegalArgumentException if the width is outside {@code [-MAX, MAX]}
     *
     * @since 0.3.0
     */
    public static Component zeroWidth(Component component, int width) {
        return Component.empty().append(component).append(comp(-width));
    }

    /**
     * Centres a zero-width component within the given width.
     * <p>
     * An offset of half the width is placed before the component and the rest after it.
     *
     * @param component the zero-width component to centre
     * @param width     the total width to centre within, usually the width before any negative offsets
     *
     * @return the centred component
     *
     * @throws IllegalArgumentException if a half width is outside {@code [-MAX, MAX]}
     *
     * @since 0.3.0
     */
    public static Component center(Component component, int width) {
        int leftWidth = width / 2;
        int rightWidth = width - leftWidth;

        return Component.empty()
          .append(comp(-leftWidth))
          .append(component)
          .append(comp(-rightWidth));
    }

}
