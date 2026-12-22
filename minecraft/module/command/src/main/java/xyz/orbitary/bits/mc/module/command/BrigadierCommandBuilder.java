/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.module.command.CommandDefinition;
import xyz.orbitary.bits.module.command.CommandDefinition.Segment;
import xyz.orbitary.bits.module.command.Condition;
import xyz.orbitary.bits.module.command.ParameterDefinition;
import xyz.orbitary.bits.util.reflection.ReflectionUtils;

import java.lang.reflect.Executable;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Function;


/**
 * Builds Brigadier command trees from {@link CommandDefinition}s and runs the matching command methods.
 * <p>
 * Each group becomes a literal node. A group's constructor arguments come after its literal, before its subcommands,
 * and the group instance is created from them. Each command ends in a node that runs it, and optional arguments let
 * it run at the node before them too. Aliases become extra literals for the same node. A failed condition or an error
 * is passed to the error handler as an exception, and the command returns {@code 0}. Conditions never hide commands.
 *
 * @param <S> the command source type
 *
 * @since 0.1.6
 */
public final class BrigadierCommandBuilder<S> {

    private final BrigadierArguments<S> arguments;
    private final Function<CommandContext<S>, ?> contextFactory;
    private final BiConsumer<S, Throwable> errorHandler;
    private final BiPredicate<S, String> hasPermission;
    private final Executor async;
    private final CommandNodeAdapter<S> adapter;

    /**
     * @param arguments      the arguments that parse each parameter type
     * @param contextFactory creates the value for parameters the platform injects, such as a context object
     * @param errorHandler   receives the source and the error of a command that did not run
     * @param hasPermission  returns true if the source holds a permission node
     * @param async          runs commands marked {@code @Async}
     *
     * @since 0.1.6
     */
    public BrigadierCommandBuilder(
      BrigadierArguments<S> arguments,
      Function<CommandContext<S>, ?> contextFactory,
      BiConsumer<S, Throwable> errorHandler,
      BiPredicate<S, String> hasPermission,
      Executor async
    ) {
        this(arguments, contextFactory, errorHandler, hasPermission, async, CommandNodeAdapter.identity());
    }

    /**
     * @param arguments      the arguments that parse each parameter type
     * @param contextFactory creates the value for parameters the platform injects, such as a context object
     * @param errorHandler   receives the source and the error of a command that did not run
     * @param hasPermission  returns true if the source holds a permission node
     * @param async          runs commands marked {@code @Async}
     * @param adapter        converts each argument type and suggestion provider into the form the platform accepts
     *
     * @since 0.2.3
     */
    public BrigadierCommandBuilder(
      BrigadierArguments<S> arguments,
      Function<CommandContext<S>, ?> contextFactory,
      BiConsumer<S, Throwable> errorHandler,
      BiPredicate<S, String> hasPermission,
      Executor async,
      CommandNodeAdapter<S> adapter
    ) {
        this.arguments = arguments;
        this.contextFactory = contextFactory;
        this.errorHandler = errorHandler;
        this.hasPermission = hasPermission;
        this.async = async;
        this.adapter = adapter;
    }

    /**
     * @param commands the commands to build, as read by {@code CommandScanner}
     *
     * @return the root literal of each command group and alias, ready to register with a Brigadier dispatcher
     *
     * @throws IllegalArgumentException if a parameter type has no Brigadier argument, a composite is optional, a
     *                                  greedy argument is not last, or a suggestion does not fit its composite
     *
     * @since 0.1.6
     */
    public List<LiteralArgumentBuilder<S>> build(List<CommandDefinition> commands) {
        Node tree = new Node();
        for (CommandDefinition command : commands) {
            Node node = tree;
            for (Segment segment : command.path()) {
                node = node.children.computeIfAbsent(segment.name(), name -> new Node());
                node.parameters = segment.parameters();
                node.aliases.addAll(segment.aliases());
            }
            node.commands.add(command);
        }
        return literals(tree.children, "");
    }

    // Brigadier copies a builder when it is added with then(), so children are built before their parent is added.
    private List<LiteralArgumentBuilder<S>> literals(Map<String, Node> children, String parent) {
        List<LiteralArgumentBuilder<S>> literals = new ArrayList<>();
        Set<String> names = new HashSet<>(children.keySet());
        children.forEach((name, node) -> {
            literals.add(literal(name, node, join(parent, name)));
            for (String alias : node.aliases) {
                if (!names.add(alias)) throw new IllegalArgumentException("Command alias '" + alias + "' conflicts with another command or alias");
                literals.add(literal(alias, node, join(parent, alias)));
            }
        });
        return literals;
    }

    private static String join(String parent, String name) {
        return parent.isEmpty() ? name : parent + " " + name;
    }

    private LiteralArgumentBuilder<S> literal(String name, Node node, String path) {
        LiteralArgumentBuilder<S> literal = LiteralArgumentBuilder.literal(name);

        List<Element<S>> groupElements = elements(node.parameters);
        for (int i = 0; i < groupElements.size(); i++) {
            if (isGreedy(groupElements.get(i).argument())) {
                throw new IllegalArgumentException("Greedy argument '" + groupElements.get(i).name() + "' cannot be a group argument of /" + name);
            }
        }

        List<ArgumentBuilder<S, ?>> methodTops = new ArrayList<>();
        Command<S> tailExecution = null;
        List<ParameterDefinition> canonical = node.commands.stream()
          .map(CommandDefinition::parameters)
          .max(java.util.Comparator.comparingInt(List::size))
          .orElse(List.of());
        for (var command : node.commands) {
            var parameters = canonicalParameters(command, canonical);
            var methodElements = elements(parameters);
            checkGreedy(methodElements, command.fullName());
            Command<S> execution = context -> run(command, parameters, context);
            var methodTop = chain(methodElements, execution, command.fullName());
            if (methodTop != null) methodTops.add(methodTop);
            if (noneRequiredFrom(methodElements, 0)) tailExecution = execution;
        }
        List<LiteralArgumentBuilder<S>> children = literals(node.children, path);

        if (groupElements.isEmpty()) {
            attach(literal, children, methodTops, tailExecution);
            return literal;
        }

        // The group's arguments form a chain under the literal. The subcommands and the group's own command hang
        // off its last argument.
        ArgumentBuilder<S, ?> top = null;
        for (int i = groupElements.size() - 1; i >= 0; i--) {
            RequiredArgumentBuilder<S, ?> argument = argument(groupElements.get(i), path);
            if (i == groupElements.size() - 1) {
                attach(argument, children, methodTops, tailExecution);
            } else {
                argument.then(top);
            }
            top = argument;
        }
        literal.then(top);
        return literal;
    }

    private void attach(ArgumentBuilder<S, ?> builder, List<LiteralArgumentBuilder<S>> children, List<ArgumentBuilder<S, ?>> methodTops, @Nullable Command<S> execution) {
        if (execution != null) builder.executes(execution);
        for (LiteralArgumentBuilder<S> child : children) builder.then(child);
        for (var methodTop : methodTops) builder.then(methodTop);
    }

    // Builds the arguments of one command as a chain. Each argument runs the command when the rest are optional.
    private @Nullable ArgumentBuilder<S, ?> chain(List<Element<S>> elements, @Nullable Command<S> execution, String command) {
        ArgumentBuilder<S, ?> top = null;
        for (int i = elements.size() - 1; i >= 0; i--) {
            RequiredArgumentBuilder<S, ?> argument = argument(elements.get(i), command);
            if (execution != null && noneRequiredFrom(elements, i + 1)) argument.executes(execution);
            if (top != null) argument.then(top);
            top = argument;
        }
        return top;
    }

    private static <S> void checkGreedy(List<Element<S>> elements, String command) {
        for (int i = 0; i < elements.size() - 1; i++) {
            if (isGreedy(elements.get(i).argument())) {
                throw new IllegalArgumentException("Greedy argument '" + elements.get(i).name() + "' must be the last argument of /" + command);
            }
        }
    }

    // A composite parameter becomes one element per part, so the parts are read and parsed in order.
    private List<Element<S>> elements(List<ParameterDefinition> parameters) {
        List<Element<S>> elements = new ArrayList<>();
        for (ParameterDefinition parameter : parameters) {
            BrigadierComposite<?> composite = arguments.composite(parameter.rawType());
            if (composite == null) {
                elements.add(new Element<>(parameter.name(), arguments.get(parameter.type()), parameter.required(), parameter.suggestions()));
                continue;
            }
            if (!parameter.required()) {
                throw new IllegalArgumentException("Composite argument '" + parameter.name() + "' cannot be optional");
            }
            List<List<String>> partSuggestions = partSuggestions(parameter, composite.parts().size());
            for (int i = 0; i < composite.parts().size(); i++) {
                BrigadierComposite.Part part = composite.parts().get(i);
                elements.add(new Element<>(partName(parameter, part), arguments.get(part.type()), true, partSuggestions.get(i)));
            }
        }
        return elements;
    }

    // Each @Suggest value of a composite holds one token per part, so the tokens of a value complete together.
    private static List<List<String>> partSuggestions(ParameterDefinition parameter, int parts) {
        List<List<String>> columns = new ArrayList<>();
        for (int i = 0; i < parts; i++) columns.add(new ArrayList<>());
        for (String value : parameter.suggestions()) {
            String[] tokens = value.trim().split(" +");
            if (tokens.length != parts) {
                throw new IllegalArgumentException("@Suggest value '" + value + "' for composite argument '" + parameter.name() + "' must have " + parts + " parts");
            }
            for (int i = 0; i < parts; i++) columns.get(i).add(tokens[i]);
        }
        return columns.stream().map(List::copyOf).toList();
    }

    private RequiredArgumentBuilder<S, ?> argument(Element<S> element, String command) {
        ArgumentType<?> type;
        try {
            type = adapter.argumentType().apply(element.argument().argumentType());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Cannot map argument '" + element.name() + "' of /" + command + ": " + e.getMessage(), e);
        }
        RequiredArgumentBuilder<S, ?> builder = RequiredArgumentBuilder.argument(element.name(), type);
        SuggestionProvider<S> suggestions = suggestions(element);
        if (suggestions != null) builder.suggests(adapter.suggestions().apply(suggestions));
        return builder;
    }

    private static boolean isGreedy(BrigadierArgument<?> argument) {
        return argument.greedy()
          || argument.argumentType() instanceof StringArgumentType string && string.getType() == StringArgumentType.StringType.GREEDY_PHRASE;
    }

    private static <S> boolean noneRequiredFrom(List<Element<S>> elements, int from) {
        return elements.stream().skip(from).noneMatch(Element::required);
    }

    private static String partName(ParameterDefinition parameter, BrigadierComposite.Part part) {
        return parameter.name() + "_" + part.name();
    }

    private static List<ParameterDefinition> canonicalParameters(CommandDefinition command, List<ParameterDefinition> canonical) {
        List<ParameterDefinition> parameters = new ArrayList<>();
        for (int i = 0; i < command.parameters().size(); i++) {
            var parameter = command.parameters().get(i);
            var shared = canonical.get(i);
            boolean sameType = parameter.type().equals(shared.type())
              || parameter.type() instanceof Class<?> left && shared.type() instanceof Class<?> right
              && ReflectionUtils.Primitive.fromOrSelf(left).equals(ReflectionUtils.Primitive.fromOrSelf(right));
            if (!sameType) {
                throw new IllegalArgumentException("Overloads of /" + command.fullName() + " must share argument types at position " + i);
            }
            parameters.add(new ParameterDefinition(parameter.index(), shared.name(), parameter.description(), parameter.required(), parameter.type(), parameter.suggestions()));
        }
        return parameters;
    }

    private int run(CommandDefinition command, List<ParameterDefinition> parameters, CommandContext<S> context) {
        S source = context.getSource();
        try {
            Condition<S> failed = failedCondition(command, source);
            if (failed != null) throw new ConditionFailedException(failed.getClass(), failed.failureMessage());
            if (!command.permissions().allows(node -> hasPermission.test(source, node))) throw new PermissionDeniedException();

            Object[] constructorArguments = resolveArguments(command.constructor(), command.constructorParameters(), context);
            Object[] methodArguments = resolveArguments(command.method(), parameters, context);
            if (command.async()) {
                async.execute(() -> invoke(command, source, constructorArguments, methodArguments));
                return 1;
            }
            return invoke(command, source, constructorArguments, methodArguments);
        } catch (CommandSyntaxException | ConditionFailedException | PermissionDeniedException e) {
            errorHandler.accept(source, e);
            return 0;
        } catch (Exception e) {
            return failed(command, source, e);
        }
    }

    private int invoke(CommandDefinition command, S source, Object[] constructorArguments, Object[] methodArguments) {
        try {
            Object owner = command.constructor().newInstance(constructorArguments);
            command.method().invoke(owner, methodArguments);
            return 1;
        } catch (Exception e) {
            return failed(command, source, e);
        }
    }

    private int failed(CommandDefinition command, S source, Exception error) {
        Throwable cause = error instanceof InvocationTargetException && error.getCause() != null ? error.getCause() : error;
        Logger.exception("Unhandled exception in command /" + command.fullName(), cause);
        errorHandler.accept(source, cause);
        return 0;
    }

    private static <S> @Nullable Condition<S> failedCondition(CommandDefinition command, S source) {
        for (Class<? extends Condition<?>> conditionClass : command.conditions()) {
            Condition<S> condition = conditionOf(conditionClass);
            if (!condition.test(source)) return condition;
        }
        return null;
    }

    private Object[] resolveArguments(Executable executable, List<ParameterDefinition> parameters, CommandContext<S> context) throws CommandSyntaxException {
        Object[] args = new Object[executable.getParameterCount()];

        if (parameters.size() < args.length) {
            Object injected = contextFactory.apply(context);
            Arrays.fill(args, injected);
        }

        for (ParameterDefinition parameter : parameters) {
            args[parameter.index()] = null;
            BrigadierComposite<?> composite = arguments.composite(parameter.rawType());
            if (composite != null) {
                Object[] parts = new Object[composite.parts().size()];
                for (int i = 0; i < parts.length; i++) {
                    BrigadierComposite.Part part = composite.parts().get(i);
                    parts[i] = arguments.get(part.type()).read(context, partName(parameter, part));
                }
                args[parameter.index()] = composite.combiner().apply(parts);
            } else if (parameter.required() || hasArgument(context, parameter.name())) {
                args[parameter.index()] = arguments.get(parameter.type()).read(context, parameter.name());
            }
        }
        return args;
    }

    private static boolean hasArgument(CommandContext<?> context, String name) {
        for (var parsed : context.getNodes()) {
            if (parsed.getNode().getName().equals(name)) return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static <S> Condition<S> conditionOf(Class<? extends Condition<?>> type) {
        return (Condition<S>) instantiate(type);
    }

    private static Object instantiate(Class<?> type) {
        try {
            return type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot instantiate " + type.getName(), e);
        }
    }

    // Completions run in order: the argument's own type, then the fixed @Suggest values, then the argument's extra provider.
    private static <S> @Nullable SuggestionProvider<S> suggestions(Element<S> element) {
        SuggestionProvider<S> own = element.argument().suggestions();
        List<String> extra = element.suggestions();
        if (own == null && extra.isEmpty()) return null;

        ArgumentType<?> type = element.argument().argumentType();
        List<SuggestionProvider<S>> extras = new ArrayList<>();
        if (!extra.isEmpty()) extras.add(BrigadierArgument.<S>suggest(extra));
        if (own != null) extras.add(own);

        // Every step adds to the same builder, so the final build holds the native and the extra completions.
        return (context, builder) -> {
            CompletableFuture<Suggestions> result = type.listSuggestions(context, builder);
            for (SuggestionProvider<S> provider : extras) {
                result = result.thenCompose(ignored -> complete(provider, context, builder));
            }
            return result.thenCompose(ignored -> builder.buildFuture());
        };
    }

    private static <S> CompletableFuture<Suggestions> complete(SuggestionProvider<S> provider, CommandContext<S> context, SuggestionsBuilder builder) {
        try {
            return provider.getSuggestions(context, builder);
        } catch (CommandSyntaxException e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private record Element<T>(String name, BrigadierArgument<T> argument, boolean required, List<String> suggestions) {}

    private static final class Node {
        private final Map<String, Node> children = new LinkedHashMap<>();
        private final List<CommandDefinition> commands = new ArrayList<>();
        private List<ParameterDefinition> parameters = List.of();
        private final Set<String> aliases = new LinkedHashSet<>();
    }

}
