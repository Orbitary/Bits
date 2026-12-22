/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import org.junit.jupiter.api.Test;
import xyz.orbitary.bits.module.command.Command;
import xyz.orbitary.bits.module.command.CommandScanner;
import xyz.orbitary.bits.module.command.Parameter;
import xyz.orbitary.bits.module.command.Suggest;
import xyz.orbitary.bits.wrapper.GreedyString;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandNodeAdapterTest {

    private static final Object SOURCE = new Object();
    private static final List<ArgumentType<?>> types = new ArrayList<>();
    private static final List<SuggestionProvider<Object>> providers = new ArrayList<>();
    private static final List<String> received = new ArrayList<>();

    public enum Mode { FAST, SLOW }

    @SuppressWarnings("unused")
    public static final class Kinds {
        @Command("kinds")
        public void kinds(int count, boolean flag, Mode mode, @Suggest("maybe") String tag, GreedyString text) {
            received.add(count + " " + flag + " " + mode + " " + tag + " " + text);
        }
    }

    @SuppressWarnings("unused")
    public static final class Plain {
        @Command("plain")
        public void plain(@Parameter("count") int count) {
        }
    }

    @Test
    void unmappedArgumentFailsWithCommandAndArgumentNames() {
        CommandNodeAdapter<Object> adapter = new CommandNodeAdapter<>(
          type -> {
              throw new IllegalArgumentException("unmapped");
          },
          provider -> provider
        );
        BrigadierCommandBuilder<Object> builder = new BrigadierCommandBuilder<>(
          BrigadierArguments.withDefaults(), ignored -> null, (source, error) -> {}, (source, node) -> true, Runnable::run, adapter
        );

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> builder.build(CommandScanner.scan(Plain.class)));

        assertEquals("Cannot map argument 'count' of /plain: unmapped", error.getMessage());
        assertEquals("unmapped", assertInstanceOf(IllegalArgumentException.class, error.getCause()).getMessage());
    }

    @Test
    void adapterSeesEveryArgumentTypeAndSuggestionProvider() throws Exception {
        CommandNodeAdapter<Object> adapter = new CommandNodeAdapter<>(
          type -> {
              types.add(type);
              return type;
          },
          provider -> {
              providers.add(provider);
              return provider;
          }
        );
        CommandDispatcher<Object> dispatcher = new CommandDispatcher<>();
        new BrigadierCommandBuilder<Object>(
          BrigadierArguments.withDefaults(), ignored -> null, (source, error) -> {}, (source, node) -> true, Runnable::run, adapter
        ).build(CommandScanner.scan(Kinds.class)).forEach(dispatcher::register);

        assertEquals(5, types.size());
        assertTrue(types.stream().anyMatch(IntegerArgumentType.class::isInstance));
        assertTrue(types.stream().anyMatch(BoolArgumentType.class::isInstance));
        assertTrue(types.stream().anyMatch(type -> type instanceof StringArgumentType string && string.getType() == StringArgumentType.StringType.GREEDY_PHRASE));
        assertEquals(2, providers.size());

        assertEquals(1, dispatcher.execute("kinds 3 true slow maybe hello world", SOURCE));
        assertEquals(List.of("3 true SLOW maybe hello world"), received);
    }

}
