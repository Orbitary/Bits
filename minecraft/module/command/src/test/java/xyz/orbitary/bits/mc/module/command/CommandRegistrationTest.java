/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import xyz.orbitary.bits.log.BasicLogger;
import xyz.orbitary.bits.log.Logger;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandRegistrationTest {

    @BeforeAll
    static void logger() {
        new BasicLogger(LoggerFactory.getLogger("test"), Logger.LogFlags.defaultFlags());
    }

    @Test
    void startRegistersOnceAndRefusesASecondStart() {
        List<List<LiteralArgumentBuilder<Object>>> registered = new ArrayList<>();
        CommandRegistration<Object> registration = new CommandRegistration<>(
          "Test",
          List::of,
          arguments -> {},
          arguments -> {},
          arguments -> new BrigadierCommandBuilder<>(arguments, ignored -> null, (source, error) -> {}, (source, node) -> true, Runnable::run),
          (roots, logged) -> {
              registered.add(roots);
              logged.run();
          }
        );

        registration.start();

        assertEquals(1, registered.size());
        assertThrows(IllegalStateException.class, registration::start);
        assertEquals(1, registered.size());
    }

}
