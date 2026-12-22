/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import java.util.function.UnaryOperator;


/**
 * Converts every argument type and suggestion provider of a command tree into the form a platform accepts.
 * {@link BrigadierCommandBuilder} applies both conversions to each argument it creates. A platform whose server copies
 * the finished tree and rejects plain Brigadier types supplies the conversions that the copy accepts.
 *
 * @param argumentType converts the argument type of each parameter
 * @param suggestions  converts the suggestion provider of each parameter that has one
 * @param <S>          the command source type
 *
 * @since 0.2.3
 */
public record CommandNodeAdapter<S>(
  UnaryOperator<ArgumentType<?>> argumentType,
  UnaryOperator<SuggestionProvider<S>> suggestions
) {

    /**
     * @param <S> the command source type
     *
     * @return an adapter that leaves every argument type and suggestion provider unchanged
     *
     * @since 0.2.3
     */
    public static <S> CommandNodeAdapter<S> identity() {
        return new CommandNodeAdapter<>(UnaryOperator.identity(), UnaryOperator.identity());
    }

}
