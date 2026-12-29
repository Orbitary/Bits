/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util.math.easing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class EasingTest {

    @ParameterizedTest
    @EnumSource(Easings.class)
    void endpointsAreFixed(Easings easing) {
        assertEquals(0f, easing.progress(0f), 1e-6f);
        assertEquals(1f, easing.progress(1f), 1e-6f);
    }

    @ParameterizedTest
    @EnumSource(value = Easings.class, names = {"LINEAR", "IN", "OUT", "IN_OUT", "IN_CUBIC", "OUT_CUBIC", "IN_OUT_CUBIC"})
    void inverseRoundTrips(Easings easing) {
        for (double x = 0.05; x < 1; x += 0.1) {
            assertEquals(x, easing.inverse(easing.progress((float)x)), 1e-5);
        }
    }

    @Test
    void savedNamesExist() {
        List<String> names = List.of(
          "linear", "in", "out", "in_out", "out_cubic", "smoothstep",
          "in_cubic", "in_out_cubic", "out_back", "in_back", "log"
        );
        for (String name : names) {
            assertNotNull(Easings.valueOf(name.toUpperCase(Locale.ROOT)));
        }
    }

}
