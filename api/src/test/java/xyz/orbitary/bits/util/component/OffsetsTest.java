/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util.component;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;


class OffsetsTest {

    private static String cp(int codePoint) {
        return new String(Character.toChars(codePoint));
    }

    private static String plain(Component component) {
        String content = component instanceof TextComponent text ? text.content() : "";
        return content + component.children().stream().map(OffsetsTest::plain).collect(Collectors.joining());
    }

    @Test
    void ofMapsEachLimitToItsCodePoint() {
        assertEquals(cp(0xCE000), Offsets.of(-8192));
        assertEquals(cp(0xCFFFF), Offsets.of(-1));
        assertEquals(cp(0xD0001), Offsets.of(1));
        assertEquals(cp(0xD2000), Offsets.of(8192));
    }

    @Test
    void ofZeroIsEmpty() {
        assertEquals("", Offsets.of(0));
    }

    @Test
    void ofRejectsOutsideLimit() {
        assertThrows(IllegalArgumentException.class, () -> Offsets.of(-8193));
        assertThrows(IllegalArgumentException.class, () -> Offsets.of(8193));
    }

    @Test
    void zeroWidthAppendsOffsetOfNegativeWidth() {
        assertEquals("ab" + cp(0xCFFF6), plain(Offsets.zeroWidth(Component.text("ab"), 10)));
    }

    @Test
    void centerSplitsWidthWithRightSideTakingTheRemainder() {
        assertEquals(cp(0xCFFFB) + "ab" + cp(0xCFFFB), plain(Offsets.center(Component.text("ab"), 10)));
        assertEquals(cp(0xCFFFD) + "ab" + cp(0xCFFFC), plain(Offsets.center(Component.text("ab"), 7)));
    }

}
