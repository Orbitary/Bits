/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util.color;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.Range;

import xyz.orbitary.bits.wrapper.Percentage;
import xyz.orbitary.bits.wrapper.collection.pair.Pair;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;


/**
 * An immutable, straight-alpha color stored as a packed {@code 0xAARRGGBB} int.
 * Every 32-bit pattern represents a valid color (including negative Java ints).
 * The RGB-only factories create opaque colors; normalized components use [0, 1].
 */
public final class Colour {
    private static final int CHANNEL_MAX = 0xFF;
    private static final int RGB_MASK = 0x00FFFFFF;
    private static final int OPAQUE_ALPHA = 0xFF000000;
    private static final int OPAQUE_WHITE = 0xFFFFFFFF;
    private static final HexFormat HEX = HexFormat.of().withUpperCase();

    private final int argb;

    private Colour(int argb) {
        this.argb = argb;
    }

    //region Factories
    public static Colour ofRGB(@Range(from = 0, to = RGB_MASK) int rgb) {
        if ((rgb & ~RGB_MASK) != 0) throw new IllegalArgumentException("RGB must be between 0x000000 and 0xFFFFFF: " + rgb);
        return new Colour(OPAQUE_ALPHA | rgb);
    }

    public static Colour of(@Range(from = 0, to = RGB_MASK) int rgb) {
        return ofRGB(rgb);
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static Colour ofARGB(int argb) {
        return new Colour(argb);
    }

    public static Colour ofRGB(
      @Range(from = 0, to = CHANNEL_MAX) int red,
      @Range(from = 0, to = CHANNEL_MAX) int green,
      @Range(from = 0, to = CHANNEL_MAX) int blue
    ) {
        return ofARGB(CHANNEL_MAX, red, green, blue);
    }

    public static Colour ofARGB(
      @Range(from = 0, to = CHANNEL_MAX) int alpha,
      @Range(from = 0, to = CHANNEL_MAX) int red,
      @Range(from = 0, to = CHANNEL_MAX) int green,
      @Range(from = 0, to = CHANNEL_MAX) int blue
    ) {
        return new Colour(pack(
          checkedChannel("Alpha", alpha),
          checkedChannel("Red", red),
          checkedChannel("Green", green),
          checkedChannel("Blue", blue)
        ));
    }

    public static Colour ofRGB(
      @Range(from = 0, to = 1) float red,
      @Range(from = 0, to = 1) float green,
      @Range(from = 0, to = 1) float blue
    ) {
        return new Colour(pack(
          CHANNEL_MAX,
          unitToByte("Red", red), unitToByte("Green", green), unitToByte("Blue", blue)
        ));
    }

    public static Colour ofARGB(
      @Range(from = 0, to = 1) float alpha,
      @Range(from = 0, to = 1) float red,
      @Range(from = 0, to = 1) float green,
      @Range(from = 0, to = 1) float blue
    ) {
        return new Colour(pack(
          unitToByte("Alpha", alpha),
          unitToByte("Red", red), unitToByte("Green", green), unitToByte("Blue", blue)
        ));
    }

    public static Colour of(
      @Range(from = 0, to = CHANNEL_MAX) int red,
      @Range(from = 0, to = CHANNEL_MAX) int green,
      @Range(from = 0, to = CHANNEL_MAX) int blue
    ) {
        return ofRGB(red, green, blue);
    }

    public static Colour of(
      @Range(from = 0, to = 1) float red,
      @Range(from = 0, to = 1) float green,
      @Range(from = 0, to = 1) float blue
    ) {
        return ofRGB(red, green, blue);
    }

    public static Colour of(
      @Range(from = 0, to = 1) float alpha,
      @Range(from = 0, to = 1) float red,
      @Range(from = 0, to = 1) float green,
      @Range(from = 0, to = 1) float blue
    ) {
        return ofARGB(alpha, red, green, blue);
    }


    public static List<Colour> listOf(@Range(from = 0, to = RGB_MASK) int... rgbColors) {
        Objects.requireNonNull(rgbColors, "rgbColors");
        return Arrays.stream(rgbColors).mapToObj(Colour::ofRGB).toList();
    }

    public static Colour of(Color color) {
        return ofARGB(Objects.requireNonNull(color, "color").getRGB());
    }

    public static Colour of(TextColor textColor) {
        return ofRGB(Objects.requireNonNull(textColor, "textColor").value() & RGB_MASK);
    }

    public static Colour of(ShadowColor shadowColor) {
        return ofARGB(Objects.requireNonNull(shadowColor, "shadowColor").value());
    }

    /**
     * Parses exactly six RGB or eight ARGB ASCII hexadecimal digits, optionally
     * prefixed with '#'. Eight-digit strings are ARGB, not CSS-style RGBA.
     */
    public static Colour of(String hexString) {
        Objects.requireNonNull(hexString, "hexString");
        int start = hexString.startsWith("#") ? 1 : 0;
        int length = hexString.length() - start;
        if (length != 6 && length != 8) {
            throw new IllegalArgumentException("Expected RRGGBB or AARRGGBB: " + hexString);
        }

        final int packed;
        try {
            packed = HEX.fromHexDigits(hexString, start, hexString.length());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid hex color: " + hexString, e);
        }
        return length == 6 ? ofRGB(packed) : ofARGB(packed);
    }

    public static Colour ofHSB(
      @Range(from = 0, to = 1) float hue,
      @Range(from = 0, to = 1) float saturation,
      @Range(from = 0, to = 1) float brightness
    ) {
        return ofHSB(hue, saturation, brightness, CHANNEL_MAX);
    }

    public static Colour ofHSB(
      @Range(from = 0, to = 1) float hue,
      @Range(from = 0, to = 1) float saturation,
      @Range(from = 0, to = 1) float brightness,
      @Range(from = 0, to = CHANNEL_MAX) int alpha
    ) {
        checkedUnit("Hue", hue);
        checkedUnit("Saturation", saturation);
        checkedUnit("Brightness", brightness);
        checkedChannel("Alpha", alpha);
        int rgb = Color.HSBtoRGB(hue, saturation, brightness) & RGB_MASK;
        return new Colour((alpha << 24) | rgb);
    }
    //endregion


    //region Accessors
    @JsonValue
    public int argb() {
        return argb;
    }

    public int rgb() {
        return argb & RGB_MASK;
    }

    public int red() {
        return (argb >>> 16) & CHANNEL_MAX;
    }

    public int green() {
        return (argb >>> 8) & CHANNEL_MAX;
    }

    public int blue() {
        return argb & CHANNEL_MAX;
    }

    public int alpha() {
        return argb >>> 24;
    }

    public float alphaFloat() {
        return alpha() / 255f;
    }

    public int[] getRGB() {
        return new int[]{red(), green(), blue()};
    }

    public int[] getARGB(@Range(from = 0, to = CHANNEL_MAX) int alpha) {
        return new int[]{checkedChannel("Alpha", alpha), red(), green(), blue()};
    }

    public int[] getARGB() {
        return new int[]{alpha(), red(), green(), blue()};
    }

    public int rgba() {
        return (argb << 8) | alpha();
    }

    public int abgr() {
        return (argb & 0xFF00FF00) | red() | (blue() << 16);
    }

    public int getHue() {
        return Math.round(getHSB()[0] * 360);
    }

    public int getSaturation() {
        int r = red(), g = green(), b = blue();
        int max = Math.max(r, Math.max(g, b));
        if (max == 0) return 0;
        int min = Math.min(r, Math.min(g, b));
        return Math.round(((max - min) / (float)max) * 100);
    }

    public int getBrightness() {
        return Math.round((Math.max(red(), Math.max(green(), blue())) / 255f) * 100);
    }

    public double getLuminance() {
        return (0.299 * red() + 0.587 * green() + 0.114 * blue()) / 255.0;
    }

    public float[] getHSB() {
        return Color.RGBtoHSB(red(), green(), blue(), null);
    }

    public int strengthRGB() {
        return (red() + green() + blue()) / 3;
    }

    //endregion


    //region Transformations
    public Colour withRed(@Range(from = 0, to = CHANNEL_MAX) int red) {
        return withChannel(16, checkedChannel("Red", red));
    }

    public Colour withRed(@Range(from = 0, to = 1) float red) {
        return withChannel(16, clampedUnitToByte("Red", red));
    }

    public Colour withGreen(@Range(from = 0, to = CHANNEL_MAX) int green) {
        return withChannel(8, checkedChannel("Green", green));
    }

    public Colour withGreen(@Range(from = 0, to = 1) float green) {
        return withChannel(8, clampedUnitToByte("Green", green));
    }

    public Colour withBlue(@Range(from = 0, to = CHANNEL_MAX) int blue) {
        return withChannel(0, checkedChannel("Blue", blue));
    }

    public Colour withBlue(@Range(from = 0, to = 1) float blue) {
        return withChannel(0, clampedUnitToByte("Blue", blue));
    }

    public Colour withAlpha(@Range(from = 0, to = CHANNEL_MAX) int alpha) {
        return withChannel(24, checkedChannel("Alpha", alpha));
    }

    public Colour withAlpha(@Range(from = 0, to = 1) float alpha) {
        return withChannel(24, clampedUnitToByte("Alpha", alpha));
    }

    public Colour scaleAlpha(double factor) {
        double scale = checkedScaleFactor(factor);
        return withChannel(24, (int)Math.round(alpha() * scale));
    }

    public Colour scaleRgb(double factor) {
        double scale = checkedScaleFactor(factor);
        return withPackedArgb(pack(
          alpha(),
          (int)Math.round(red() * scale),
          (int)Math.round(green() * scale),
          (int)Math.round(blue() * scale)
        ));
    }

    public Colour opaque() {
        return withAlpha(CHANNEL_MAX);
    }

    public Colour multiply(Colour other) {
        Objects.requireNonNull(other, "other");
        if (argb == OPAQUE_WHITE) return other;
        if (other.argb == OPAQUE_WHITE) return this;

        return withPackedArgb(pack(
          alpha() * other.alpha() / CHANNEL_MAX,
          red() * other.red() / CHANNEL_MAX,
          green() * other.green() / CHANNEL_MAX,
          blue() * other.blue() / CHANNEL_MAX
        ));
    }

    //endregion


    //region Conversions
    public TextColor textColor() {
        return TextColor.color(rgb());
    }

    public ShadowColor shadowColor() {
        return ShadowColor.shadowColor(argb);
    }

    public Color color() {
        return new Color(argb, true);
    }

    //endregion


    //region Utilities delegated to ColorUtils
    public Colour lighten(@Range(from = -1, to = 1) double amount) {
        return ColorUtils.lighten(this, amount);
    }

    public Colour randomize(@Range(from = 0, to = 1) double amount) {
        return ColorUtils.randomize(this, amount);
    }

    public Colour mix(Colour other) {
        return ColorUtils.mix(List.of(this, other));
    }

    public Colour mix(Colour other, Percentage percentage) {
        Objects.requireNonNull(other, "other");
        var weight = Objects.requireNonNull(percentage, "percentage").get();
        return ColorUtils.mixWeighted(List.of(
          Pair.immutable(this, 1 - weight), Pair.immutable(other, weight)));
    }

    public Colour shiftSaturation(@Range(from = -1, to = 1) double amount) {
        return ColorUtils.shiftSaturation(this, amount);
    }

    public Colour lerp(Percentage t, Colour... others) {
        Objects.requireNonNull(t, "t");
        Objects.requireNonNull(others, "others");
        List<Colour> colors = new ArrayList<>(others.length + 1);
        colors.add(this);
        for (Colour other : others) {
            colors.add(Objects.requireNonNull(other, "other color"));
        }
        return ColorUtils.lerp(t, Collections.unmodifiableList(colors));
    }

    //endregion


    //region Object overrides

    /**
     * Canonical, uppercase {@code #AARRGGBB} representation.
     */
    @Override
    public String toString() {
        return "#" + HEX.toHexDigits(argb);
    }

    @Override
    public int hashCode() {
        return argb;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof Colour color && argb == color.argb);
    }

    //endregion


    //region Internal helpers
    private static int pack(int alpha, int red, int green, int blue) {
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private Colour withChannel(int shift, int value) {
        return withPackedArgb((argb & ~(CHANNEL_MAX << shift)) | (value << shift));
    }

    private Colour withPackedArgb(int packed) {
        return packed == argb ? this : new Colour(packed);
    }
    //endregion


    //region Checks
    private static int checkedChannel(String name, int value) {
        if (value < 0 || value > CHANNEL_MAX) throw new IllegalArgumentException(name + " must be between 0 and 255: " + value);
        return value;
    }

    private static void checkedUnit(String name, float value) {
        if (!(value >= 0f && value <= 1f)) throw new IllegalArgumentException(name + " must be finite and between 0 and 1: " + value);
    }

    private static int unitToByte(String name, float value) {
        checkedUnit(name, value);
        return Math.round(value * CHANNEL_MAX);
    }

    private static int clampedUnitToByte(String name, float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException(name + " must be finite: " + value);
        return Math.round(Math.clamp(value, 0f, 1f) * CHANNEL_MAX);
    }

    private static double checkedScaleFactor(double factor) {
        if (!Double.isFinite(factor)) throw new IllegalArgumentException("Scale factor must be finite: " + factor);
        return Math.clamp(factor, 0.0, 1.0);
    }
    //endregion
}
