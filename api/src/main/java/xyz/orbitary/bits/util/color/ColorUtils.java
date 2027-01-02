/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util.color;

import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.Range;

import xyz.orbitary.bits.wrapper.Percentage;
import xyz.orbitary.bits.wrapper.collection.pair.Pair;

import java.util.Arrays;
import java.util.List;

import static java.awt.Color.HSBtoRGB;
import static xyz.orbitary.bits.util.Randomness.RANDOM;


/**
 * Utility methods for transforming and combining {@link Colour} values.
 */
public final class ColorUtils {
    private ColorUtils() {}

    /**
     * Returns a colour lightened or darkened by the specified amount.
     *
     * @param color  the source colour
     * @param amount the adjustment in {@code [-1, 1]}; positive values lighten, negative values darken
     *
     * @return a new {@link Colour} with adjusted brightness
     */
    public static Colour lighten(final Colour color, @Range(from = -1, to = 1) final double amount) {
        return Colour.ofRGB(Colors.lightenColour(color.rgb(), amount)).withAlpha(color.alpha());
    }

    /**
     * Returns a colour with each RGB component randomly varied by up to the specified amount.
     *
     * @param color  the source colour
     * @param amount the maximum variation per channel in {@code [0, 1]}; {@code 0} returns the original colour
     *
     * @return a new {@link Colour} with randomised RGB components, clamped to {@code [0, 255]}
     */
    public static Colour randomize(final Colour color, @Range(from = 0, to = 1) final double amount) {
        final double clampedAmount = Math.clamp(amount, 0.0, 1.0);
        final int variation = (int)(255 * clampedAmount);

        final int r = color.red();
        final int g = color.green();
        final int b = color.blue();

        final int newR = Math.clamp(r + RANDOM.nextInt(-variation, variation + 1), 0, 255);
        final int newG = Math.clamp(g + RANDOM.nextInt(-variation, variation + 1), 0, 255);
        final int newB = Math.clamp(b + RANDOM.nextInt(-variation, variation + 1), 0, 255);

        return Colour.ofARGB(color.alpha(), newR, newG, newB);
    }

    /**
     * Interpolates between a list of colours at the given position.
     *
     * @param percentage the position along the gradient; {@code 0} returns the first colour,
     *                   {@code 1} returns the last
     * @param colors     the colour stops to interpolate across; must not be empty
     *
     * @return a new {@link Colour} linearly interpolated between the two nearest colour stops
     *
     * @throws IllegalArgumentException if {@code colors} is empty
     */
    public static Colour lerp(final Percentage percentage, final List<Colour> colors) {
        final int n = colors.size();
        if (n == 0) throw new IllegalArgumentException("Color list must not be empty");
        if (n == 1) return colors.getFirst();

        float value = percentage.get();
        if (value <= 0.0) return colors.getFirst();
        if (value >= 1.0) return colors.get(n - 1);

        final float scaledFactor = value * (n - 1);
        final int index = (int)scaledFactor;
        final float localFactor = scaledFactor - index;

        final Colour color1 = colors.get(index);
        final Colour color2 = colors.get(Math.min(index + 1, n - 1));

        final int r = Math.round(color1.red() + localFactor * (color2.red() - color1.red()));
        final int g = Math.round(color1.green() + localFactor * (color2.green() - color1.green()));
        final int b = Math.round(color1.blue() + localFactor * (color2.blue() - color1.blue()));
        final int a = Math.round(color1.alpha() + localFactor * (color2.alpha() - color1.alpha()));

        return Colour.ofARGB(a, r, g, b);
    }

    public static Colour lerp(final Percentage percentage, final Colour... colors) {
        return lerp(percentage, Arrays.asList(colors));
    }


    /**
     * Converts an opacity to an 8-bit alpha channel value for {@link Colour#withAlpha(int)}.
     *
     * @param opacity the opacity; clamped to {@code [0, 1]}
     *
     * @return the alpha channel in {@code [0, 255]}
     */
    public static int alpha(final double opacity) {
        return (int)Math.floor(Math.clamp(opacity, 0.0, 1.0) * 255);
    }

    /**
     * Shifts the hue of the given colour by the specified number of degrees.
     *
     * @param color   the source colour
     * @param degrees the hue rotation in degrees; wraps around the hue wheel, so any value is valid
     *
     * @return a new {@link Colour} with the hue rotated by {@code degrees}
     */
    public static Colour shiftHue(final Colour color, final double degrees) {
        final float[] hsb = color.getHSB();
        final float hueShift = (float)(degrees / 360.0);

        float newHue = (hsb[0] + hueShift) % 1.0f;
        if (newHue < 0) newHue += 1.0f;

        return Colour.ofHSB(newHue, hsb[1], hsb[2], color.alpha());
    }

    /**
     * Shifts the HSB saturation of the given colour by the specified delta, clamped to {@code [0, 1]}.
     *
     * @param color the source colour
     * @param shift the saturation delta; positive values increase saturation, negative values decrease it
     *
     * @return a new {@link Colour} with adjusted saturation
     */
    public static Colour shiftSaturation(final Colour color, final double shift) {
        final float[] hsb = color.getHSB();
        float newSaturation = hsb[1] + (float)shift;
        newSaturation = Math.clamp(newSaturation, 0.0f, 1.0f);

        return Colour.ofHSB(hsb[0], newSaturation, hsb[2], color.alpha());
    }

    /**
     * Returns the weighted average colour of a list by averaging each RGBA component independently.
     *
     * @param colors the colours and their corresponding weights to mix; must not be empty
     *
     * @return a new {@link Colour} representing the weighted average of all supplied colours
     *
     * @throws IllegalArgumentException if {@code colors} is empty, contains non-finite or negative weights, or total weight is zero
     */
    public static Colour mixWeighted(final List<? extends Pair<Colour, Float>> colors) {
        if (colors.isEmpty()) throw new IllegalArgumentException("Color list must not be empty");


        float totalR = 0, totalG = 0, totalB = 0, totalA = 0;
        float totalWeight = 0;

        for (final Pair<Colour, Float> entry : colors) {
            final Colour color = entry.getFirst();
            final float weight = entry.getSecond();

            if (!Float.isFinite(weight) || weight < 0) throw new IllegalArgumentException("Weight must be finite and non-negative: " + weight);

            totalR += (long)color.red() * weight;
            totalG += (long)color.green() * weight;
            totalB += (long)color.blue() * weight;
            totalA += (long)color.alpha() * weight;
            totalWeight += weight;
        }

        if (totalWeight == 0) throw new IllegalArgumentException("Total weight must be greater than zero");

        return Colour.ofARGB(
          (int)(totalA / totalWeight), (int)(totalR / totalWeight), (int)(totalG / totalWeight), (int)(totalB / totalWeight)
        );
    }

    /**
     * Returns the unweighted average colour of a list (all weights equal to 1).
     *
     * @param colors the colours to mix; must not be empty
     *
     * @return a new {@link Colour} representing the average of all supplied colours
     *
     * @throws IllegalArgumentException if {@code colors} is empty
     */
    public static Colour mix(final List<Colour> colors) {
        return mixWeighted(colors.stream()
          .map(color -> Pair.immutable(color, 1f))
          .toList());
    }

    /**
     * Returns the inversion of the given colour by subtracting each RGB component from 255.
     *
     * @param color the colour to invert
     *
     * @return a new {@link Colour} with all RGB channels inverted
     */
    public static Colour invert(final Colour color) {
        return Colour.ofRGB(Colors.invertColor(color.rgb())).withAlpha(color.alpha());
    }

    /**
     * Converts the given colour to greyscale using its perceptual luminance.
     *
     * @param color the colour to convert
     *
     * @return a new {@link Colour} where all RGB components equal the luminance-derived grey value
     */
    public static Colour toGrayscale(final Colour color) {
        final int gray = (int)(color.getLuminance() * 255);
        return Colour.ofARGB(color.alpha(), gray, gray, gray);
    }

    /**
     * Returns the Euclidean distance between two colours in RGB space.
     *
     * @param color1 the first colour
     * @param color2 the second colour
     *
     * @return the distance; {@code 0.0} for identical colours, up to ~441.7 for black vs. white
     */
    public static double distance(final Colour color1, final Colour color2) {
        final double dr = color1.red() - color2.red();
        final double dg = color1.green() - color2.green();
        final double db = color1.blue() - color2.blue();

        return Math.sqrt(dr * dr + dg * dg + db * db);
    }

    /**
     * Returns the {@link NamedTextColor} nearest to the given colour.
     *
     * @param color the colour to match
     *
     * @return the closest {@link NamedTextColor} by perceptual distance
     */
    public static NamedTextColor getClosestNamedTextColor(final Colour color) {
        return NamedTextColor.nearestTo(color.textColor());
    }


    /**
     * Clamps the HSB brightness of the given colour to the specified range.
     *
     * @param color the source colour
     * @param min   the minimum brightness; clamped to {@code [0, 1]}
     * @param max   the maximum brightness; clamped to {@code [min, 1]}
     *
     * @return a new {@link Colour} with brightness constrained to {@code [min, max]}
     */
    public static Colour clampBrightness(final Colour color, final double min, final double max) {
        final float minClamped = (float)Math.clamp(min, 0.0, 1.0);
        final float maxClamped = (float)Math.clamp(max, minClamped, 1.0);

        final float[] hsb = color.getHSB();
        final float clampedBrightness = Math.clamp(hsb[2], minClamped, maxClamped);

        return Colour.ofHSB(hsb[0], hsb[1], clampedBrightness, color.alpha());
    }

    /**
     * Returns a fully-saturated rainbow colour for the given position along the hue cycle.
     *
     * @param t the position in the hue cycle; wraps via modulo, so any value is valid
     *
     * @return a new {@link Colour} at full saturation and brightness for the computed hue
     */
    public static Colour getRainbowColor(double t) {
        t = t % 1.0;
        float hue = (float)t;
        int rgb = HSBtoRGB(hue, 1.0f, 1.0f);
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return Colour.of(r, g, b);
    }

}
