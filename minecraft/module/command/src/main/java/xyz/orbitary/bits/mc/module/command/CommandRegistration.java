/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.module.command.CommandDefinition;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;


/**
 * The startup sequence every platform repeats: the Brigadier defaults, the platform's arguments, the custom arguments,
 * a scan of the classpath, the command tree and its registration. The platform's registration logs the success line
 * through the callback it receives, once the commands are really registered.
 * <p>
 * Start it once. A second start throws, because a platform that registers its commands twice would run each command
 * twice.
 *
 * @param <S> the command source type
 *
 * @since 0.2.3
 */
public final class CommandRegistration<S> {

    private final String platform;
    private final Supplier<List<CommandDefinition>> scanner;
    private final Consumer<BrigadierArguments<S>> platformArguments;
    private final Consumer<BrigadierArguments<S>> customArguments;
    private final Function<BrigadierArguments<S>, BrigadierCommandBuilder<S>> builder;
    private final BiConsumer<List<LiteralArgumentBuilder<S>>, Runnable> register;
    private boolean started;

    /**
     * @param platform          the platform name shown in the success line, such as {@code Fabric}
     * @param scanner           reads the platform's commands, such as {@code CommandScanner.scanAll}
     * @param platformArguments adds the platform's argument types on top of the Brigadier defaults
     * @param customArguments   adds argument types beyond the defaults, such as a mod's own types
     * @param builder           creates the builder for the arguments, with the platform's source handling and node adapter
     * @param register          receives the root literals, and registers them with the platform. It calls the given
     *                          runnable once the commands are registered, which logs the success line
     *
     * @since 0.2.3
     */
    public CommandRegistration(
      String platform,
      Supplier<List<CommandDefinition>> scanner,
      Consumer<BrigadierArguments<S>> platformArguments,
      Consumer<BrigadierArguments<S>> customArguments,
      Function<BrigadierArguments<S>, BrigadierCommandBuilder<S>> builder,
      BiConsumer<List<LiteralArgumentBuilder<S>>, Runnable> register
    ) {
        this.platform = platform;
        this.scanner = scanner;
        this.platformArguments = platformArguments;
        this.customArguments = customArguments;
        this.builder = builder;
        this.register = register;
    }

    /**
     * @throws IllegalStateException if the commands were already started
     *
     * @since 0.2.3
     */
    public synchronized void start() {
        if (started) throw new IllegalStateException("Commands are already registered with " + platform);
        started = true;

        BrigadierArguments<S> arguments = BrigadierArguments.withDefaults();
        platformArguments.accept(arguments);
        customArguments.accept(arguments);

        List<CommandDefinition> definitions = scanner.get();
        List<LiteralArgumentBuilder<S>> roots = builder.apply(arguments).build(definitions);
        register.accept(roots, () -> Logger.success("Registered " + definitions.size() + " commands with " + platform));
    }

}
