/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ComponentArgument;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.flag.FeatureFlags;

import java.util.function.UnaryOperator;


/**
 * Minecraft 26.3 differences for Paper commands.
 *
 * @since 0.2.3
 */
final class PaperCommandVersion {

    private PaperCommandVersion() {}

    static ArgumentType<?> biome() {
        return ResourceArgument.resource(buildContext(), Registries.BIOME);
    }

    static ArgumentType<?> textComponent() {
        return ComponentArgument.textComponent(buildContext());
    }

    static ArgumentType<?> particle() {
        return ParticleArgument.particle(buildContext());
    }

    static UnaryOperator<ArgumentType<?>> argumentType() {
        return UnaryOperator.identity();
    }

    static UnaryOperator<SuggestionProvider<CommandSourceStack>> suggestions() {
        return UnaryOperator.identity();
    }

    private static CommandBuildContext buildContext() {
        return CommandBuildContext.simple(MinecraftServer.getServer().registryAccess(), FeatureFlags.DEFAULT_FLAGS);
    }

}
