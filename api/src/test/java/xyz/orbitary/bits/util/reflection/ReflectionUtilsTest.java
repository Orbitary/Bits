/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util.reflection;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;


class ReflectionUtilsTest {
    private static class Impl implements Runnable {
        @Override
        public void run() {}
    }

    private static class Target {
        private final Runnable runnable;

        private Target(Runnable runnable) {
            this.runnable = runnable;
        }
    }

    @Test
    void tryCreateResolvesAssignablePrivateConstructor() {
        var created = ReflectionUtils.Instance.tryCreate(Target.class, new Impl());

        assertTrue(created.isPresent());
        assertInstanceOf(Impl.class, created.get().runnable);
    }
}
