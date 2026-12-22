/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.DetectedVersion;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import xyz.orbitary.bits.log.BasicLogger;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.mc.module.command.BrigadierArgument;
import xyz.orbitary.bits.mc.module.command.BrigadierArguments;
import xyz.orbitary.bits.mc.module.command.BrigadierCommandBuilder;
import xyz.orbitary.bits.module.command.CommandDefinition;
import xyz.orbitary.bits.module.command.ParameterDefinition;
import xyz.orbitary.bits.module.command.PermissionRule;
import xyz.orbitary.bits.util.reflection.ReflectionUtils;
import xyz.orbitary.bits.wrapper.GreedyString;
import xyz.orbitary.bits.wrapper.Link;

import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;


class VanillaCommandTreeTest {

    private static final List<String> ARGUMENTS = List.of("text", "flag", "count", "big", "ratio", "scale", "mode", "tag", "link", "player", "players", "rest");

    @BeforeAll
    static void setUp() {
        new BasicLogger(LoggerFactory.getLogger("test"), Logger.LogFlags.defaultFlags());
        ReflectionUtils.setClassloader(VanillaCommandTreeTest.class.getClassLoader());
        SharedConstants.setVersion(DetectedVersion.BUILT_IN);
        Bootstrap.bootStrap();
    }

    public enum Mode { FAST, SLOW }

    @SuppressWarnings("unused")
    public static final class Kinds {
        public void all(String text, boolean flag, int count, long big, float ratio, double scale, Mode mode, String tag, Link link, ServerPlayer player, Collection<ServerPlayer> players, GreedyString rest) {}
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher() throws ReflectiveOperationException {
        BrigadierArguments<CommandSourceStack> arguments = BrigadierArguments.withDefaults();
        ServerCommandArguments.registerDefaults(arguments);
        arguments.register(Integer.class, BrigadierArgument.of(IntegerArgumentType.integer(1, 10), (context, name) -> context.getArgument(name, Integer.class)));
        arguments.register(Long.class, BrigadierArgument.of(LongArgumentType.longArg(1, 10), (context, name) -> context.getArgument(name, Long.class)));
        arguments.register(Float.class, BrigadierArgument.of(FloatArgumentType.floatArg(1, 10), (context, name) -> context.getArgument(name, Float.class)));
        arguments.register(Double.class, BrigadierArgument.of(DoubleArgumentType.doubleArg(1, 10), (context, name) -> context.getArgument(name, Double.class)));

        Method method = Kinds.class.getMethod("all", String.class, boolean.class, int.class, long.class, float.class, double.class, Mode.class, String.class, Link.class, ServerPlayer.class, Collection.class, GreedyString.class);
        Type[] types = method.getGenericParameterTypes();
        List<ParameterDefinition> parameters = List.of(
          new ParameterDefinition(0, "text", "", true, types[0], List.of()),
          new ParameterDefinition(1, "flag", "", true, types[1], List.of()),
          new ParameterDefinition(2, "count", "", true, types[2], List.of()),
          new ParameterDefinition(3, "big", "", true, types[3], List.of()),
          new ParameterDefinition(4, "ratio", "", true, types[4], List.of()),
          new ParameterDefinition(5, "scale", "", true, types[5], List.of()),
          new ParameterDefinition(6, "mode", "", true, types[6], List.of()),
          new ParameterDefinition(7, "tag", "", true, types[7], List.of("alpha", "beta")),
          new ParameterDefinition(8, "link", "", true, types[8], List.of()),
          new ParameterDefinition(9, "player", "", true, types[9], List.of()),
          new ParameterDefinition(10, "players", "", true, types[10], List.of()),
          new ParameterDefinition(11, "rest", "", true, types[11], List.of())
        );
        CommandDefinition command = new CommandDefinition(
          List.of(new CommandDefinition.Segment("vanilla", "", List.of(), List.of()), new CommandDefinition.Segment("all", "", List.of(), List.of())),
          Kinds.class,
          method,
          parameters,
          false,
          List.of(),
          new PermissionRule("", List.of()),
          Kinds.class.getDeclaredConstructor(),
          List.of()
        );

        List<LiteralArgumentBuilder<CommandSourceStack>> roots = new BrigadierCommandBuilder<CommandSourceStack>(
          arguments,
          context -> null,
          (source, error) -> {},
          (source, node) -> true,
          Runnable::run,
          VersionedCommandNodes.adapter()
        ).build(List.of(command));

        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        roots.forEach(dispatcher::register);
        return dispatcher;
    }

    private static ArgumentType<?> argument(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
        CommandNode<CommandSourceStack> node = dispatcher.getRoot().getChild("vanilla").getChild("all");
        for (String segment : ARGUMENTS.subList(0, ARGUMENTS.indexOf(name) + 1)) node = node.getChild(segment);
        return ((ArgumentCommandNode<CommandSourceStack, ?>) node).getType();
    }

    @Test
    void everyArgumentKindPassesTheVanillaCopies() throws ReflectiveOperationException {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher();

        assertNotNull(SuggestionBox.fromFullTree(dispatcher));
        assertNotNull(ParseBox.fromFullTree(dispatcher));
        for (String name : ARGUMENTS) {
            assertInstanceOf(SerializableArgument.BrigadierWrapper.class, argument(dispatcher, name), name);
        }
    }

    @Test
    void numbersKeepTheirBounds() throws ReflectiveOperationException, CommandSyntaxException {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher();
        ArgumentType<?> count = argument(dispatcher, "count");
        ArgumentType<?> big = argument(dispatcher, "big");
        ArgumentType<?> ratio = argument(dispatcher, "ratio");
        ArgumentType<?> scale = argument(dispatcher, "scale");

        assertEquals(5, count.parse(new StringReader("5")));
        assertThrows(CommandSyntaxException.class, () -> count.parse(new StringReader("11")));
        assertThrows(CommandSyntaxException.class, () -> big.parse(new StringReader("0")));
        assertThrows(CommandSyntaxException.class, () -> ratio.parse(new StringReader("11")));
        assertThrows(CommandSyntaxException.class, () -> scale.parse(new StringReader("0")));
    }

}
