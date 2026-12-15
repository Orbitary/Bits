/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


class UpdateCheckerTest {
    @Test
    void extractsBaseVersion() {
        assertEquals("0.2.2", UpdateChecker.baseVersion("0.2.2-26.4-paper"));
        assertEquals("0.2.2", UpdateChecker.baseVersion("0.2.2"));
    }

    @Test
    void configDefaultsToEnabledAndWritesDefaultFile(@TempDir Path dir) throws Exception {
        var config = dir.resolve("config.yml");
        assertTrue(UpdateChecker.isEnabled(config));

        UpdateChecker.writeDefaultConfig(config);
        assertTrue(Files.isRegularFile(config));
        assertTrue(UpdateChecker.isEnabled(config));

        Files.writeString(config, "update-checker:\n  enabled: false\n");
        assertFalse(UpdateChecker.isEnabled(config));
    }

    @Test
    void comparesVersionsNumerically() {
        assertTrue(UpdateChecker.compareVersions("0.10.0", "0.9.0") > 0);
        assertTrue(UpdateChecker.compareVersions("0.2.2", "0.2.10") < 0);
        assertEquals(0, UpdateChecker.compareVersions("0.2.2", "0.2.2"));
        assertEquals(0, UpdateChecker.compareVersions("0.2", "0.2.0"));
    }
}
