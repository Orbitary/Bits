/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import xyz.orbitary.bits.Bits;
import xyz.orbitary.bits.lifecycle.manager.BitsModule;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.mc.module.command.BrigadierArguments;
import xyz.orbitary.bits.mc.module.command.BrigadierCommandBuilder;
import xyz.orbitary.bits.mc.module.command.VanillaArgumentTypes;
import xyz.orbitary.bits.module.command.CommandDefinition;
import xyz.orbitary.bits.module.command.CommandScanner;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;


/**
 * Registers every {@link xyz.orbitary.bits.module.command.Command} in the classpath with a Fabric command dispatcher.
 * <p>
 * The platform decides when a dispatcher is available: {@code onDispatcher} is given the callback that receives
 * each dispatcher, and registers it with the platform's command registration event.
 * <p>
 * Start the manager before the platform builds its commands. Since Minecraft 26.4 the server reads its commands from
 * a copy made as soon as the registration event ends, so a dispatcher that receives the commands later never runs
 * them. Starting the manager again has no effect.
 *
 * @param <S> the Fabric command source type
 *
 * @since 0.1.6
 */
public class FabricCommandManager<S> implements BitsModule {

    private final Class<?> contextType;
    private final Function<CommandContext<S>, ?> contextFactory;
    private final Consumer<BrigadierArguments<S>> customArguments;
    private final BiConsumer<S, Throwable> errorHandler;
    private final BiPredicate<S, String> hasPermission;
    private final Consumer<Consumer<CommandDispatcher<S>>> onDispatcher;
    private boolean started;

    /**
     * @param customArguments adds argument types beyond the defaults, such as a mod's own types
     * @param errorHandler    sends an error to the source of a command that did not run
     * @param hasPermission   returns true if the source holds a permission node
     * @param onDispatcher    subscribes to the platform's command registration, passing each dispatcher to the callback
     *
     * @since 0.1.6
     */
    public FabricCommandManager(
      Consumer<BrigadierArguments<S>> customArguments,
      BiConsumer<S, Throwable> errorHandler,
      BiPredicate<S, String> hasPermission,
      Consumer<Consumer<CommandDispatcher<S>>> onDispatcher
    ) {
        this(Void.class, ignored -> null, customArguments, errorHandler, hasPermission, onDispatcher);
    }

    /**
     * @param contextType     the type of the source object that command methods may declare as a parameter
     * @param contextFactory  creates the source object injected into a command method from the executing command
     * @param customArguments adds argument types beyond the defaults, such as a mod's own types
     * @param errorHandler    sends an error to the source of a command that did not run
     * @param hasPermission   returns true if the source holds a permission node
     * @param onDispatcher    subscribes to the platform's command registration, passing each dispatcher to the callback
     *
     * @since 0.1.12
     */
    public FabricCommandManager(
      Class<?> contextType,
      Function<CommandContext<S>, ?> contextFactory,
      Consumer<BrigadierArguments<S>> customArguments,
      BiConsumer<S, Throwable> errorHandler,
      BiPredicate<S, String> hasPermission,
      Consumer<Consumer<CommandDispatcher<S>>> onDispatcher
    ) {
        this.contextType = contextType;
        this.contextFactory = contextFactory;
        this.customArguments = customArguments;
        this.errorHandler = errorHandler;
        this.hasPermission = hasPermission;
        this.onDispatcher = onDispatcher;
    }

    @Override
    public void startup() {
        if (started) return;
        started = true;

        BrigadierArguments<S> arguments = BrigadierArguments.withDefaults();
        customArguments.accept(arguments);

        List<CommandDefinition> definitions = CommandScanner.scanAll(contextType::equals);
        BrigadierCommandBuilder<S> builder = new BrigadierCommandBuilder<>(
          arguments,
          contextFactory,
          errorHandler,
          hasPermission,
          runnable -> Bits.get().runLaterAsync(runnable, 0),
          VanillaArgumentTypes::serializable
        );
        List<LiteralArgumentBuilder<S>> roots = builder.build(definitions);

        onDispatcher.accept(dispatcher -> {
            roots.forEach(dispatcher::register);
            Logger.success("Registered " + definitions.size() + " commands with Fabric");
        });
    }

}
