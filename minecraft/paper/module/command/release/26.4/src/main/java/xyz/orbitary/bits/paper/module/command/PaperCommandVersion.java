/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.ComponentArgument;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.FloatArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.LongArgument;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;


/**
 * Minecraft 26.4 differences for Paper commands.
 *
 * @since 0.2.3
 */
final class PaperCommandVersion {

    private PaperCommandVersion() {}

    static ArgumentType<?> biome() {
        return ResourceArgument.resource(Registries.BIOME);
    }

    static ArgumentType<?> textComponent() {
        return ComponentArgument.textComponent();
    }

    static ArgumentType<?> particle() {
        return ParticleArgument.particle();
    }

    static UnaryOperator<ArgumentType<?>> argumentType() {
        return type -> switch (type) {
            case BoolArgumentType ignored -> BooleanArgument.bool();
            case IntegerArgumentType bounds -> IntegerArgument.integer(bounds.getMinimum(), bounds.getMaximum());
            case LongArgumentType bounds -> LongArgument.longArg(bounds.getMinimum(), bounds.getMaximum());
            case FloatArgumentType bounds -> FloatArgument.floatArg(bounds.getMinimum(), bounds.getMaximum());
            case DoubleArgumentType bounds -> DoubleArgument.doubleArg(bounds.getMinimum(), bounds.getMaximum());
            case StringArgumentType string -> switch (string.getType()) {
                case SINGLE_WORD -> StringArgument.word();
                case QUOTABLE_PHRASE -> StringArgument.string();
                case GREEDY_PHRASE -> StringArgument.greedyString();
            };
            case SerializableArgument.BrigadierWrapper<?> wrapper -> wrapper;
            default -> throw new IllegalArgumentException("No Paper 26.4 argument type for: " + type);
        };
    }

    static UnaryOperator<SuggestionProvider<CommandSourceStack>> suggestions() {
        return provider -> SuggestionProviders.serverOnly((server, context, builder) -> {
            CommandSourceStack source = context.getSource().entity() instanceof ServerPlayer player
                                        ? player.createCommandSourceStack()
                                        : server.createCommandSourceStack();
            return source == null ? Suggestions.empty() : provider.getSuggestions(withSource(context, source), builder);
        });
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static CommandContext<CommandSourceStack> withSource(CommandContext<?> context, CommandSourceStack source) {
        Map arguments = new HashMap<String, ParsedArgument>();
        for (ParsedCommandNode<?> parsed : context.getNodes()) {
            if (parsed.getNode() instanceof ArgumentCommandNode<?, ?> argument) {
                StringRange range = parsed.getRange();
                arguments.put(argument.getName(), new ParsedArgument(range.getStart(), range.getEnd(), context.getArgument(argument.getName(), Object.class)));
            }
        }
        CommandContext child = context.getChild() == null ? null : withSource(context.getChild(), source);
        return new CommandContext(
          source,
          context.getInput(),
          arguments,
          context.getCommand(),
          context.getRootNode(),
          context.getNodes(),
          context.getRange(),
          child,
          context.getRedirectModifier(),
          context.isForked()
        );
    }

}
