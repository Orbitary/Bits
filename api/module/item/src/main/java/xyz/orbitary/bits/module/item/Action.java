/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * A chain of steps that a handler builds for one use. The steps run in order when the dispatcher calls them.
 * <p>
 * Consumption is checked where {@link #consume} sits in the chain, but taken only when the chain ends with
 * {@link ItemResult#SUCCESS} or runs to its end, so a later failing step leaves the stack whole.
 *
 * @param <C> the context type
 *
 * @since 0.4.0
 */
public final class Action<C extends ItemContext> {
    private final List<Step<C>> steps = new ArrayList<>();
    private boolean success;

    Action() {}

    /**
     * Stops the chain with {@link ItemResult#FAIL} when the condition is false.
     *
     * @param condition the condition that must hold
     *
     * @return this action
     *
     * @since 0.4.0
     */
    public Action<C> require(Predicate<? super C> condition) {
        steps.add(new Step.Require<C>(condition));
        return this;
    }

    /**
     * Stops the chain with {@link ItemResult#PASS} when the condition is false, so the next handler runs.
     *
     * @param condition the condition that must hold
     *
     * @return this action
     *
     * @since 0.4.0
     */
    public Action<C> when(Predicate<? super C> condition) {
        steps.add(new Step.When<C>(condition));
        return this;
    }

    /**
     * Stops the chain with {@link ItemResult#FAIL} when the item's cooldown group is busy, otherwise starts the item's own
     * cooldown at once.
     *
     * @return this action
     *
     * @since 0.4.0
     */
    public Action<C> cooldown() {
        steps.add(new Step.Cooldown<C>(null));
        return this;
    }

    /**
     * Stops the chain with {@link ItemResult#FAIL} when the item's cooldown group is busy, otherwise starts a cooldown of
     * the given length at once.
     *
     * @param duration the length of the cooldown
     *
     * @return this action
     *
     * @since 0.4.0
     */
    public Action<C> cooldown(Duration duration) {
        steps.add(new Step.Cooldown<C>(duration));
        return this;
    }

    /**
     * Takes items from the stack when the chain ends with success or runs to its end. Stops the chain with
     * {@link ItemResult#FAIL} when the stack cannot give that many.
     *
     * @param amount the number of items to take, at least 1
     *
     * @return this action
     *
     * @throws IllegalArgumentException when the amount is below 1
     *
     * @since 0.4.0
     */
    public Action<C> consume(int amount) {
        if (amount < 1) throw new IllegalArgumentException("Consumed amount must be positive: " + amount);
        steps.add(new Step.Consume<C>(amount));
        return this;
    }

    /**
     * Runs a step. An exception stops the dispatch, which logs it and counts the result as {@link ItemResult#FAIL}.
     *
     * @param step the step to run
     *
     * @return this action
     *
     * @since 0.4.0
     */
    public Action<C> run(Consumer<? super C> step) {
        steps.add(new Step.Run<C>(step));
        return this;
    }

    /**
     * Runs a step that decides the result. Anything but {@link ItemResult#PASS} ends the chain.
     *
     * @param step the step to run
     *
     * @return this action
     *
     * @since 0.4.0
     */
    public Action<C> handle(Function<? super C, ItemResult> step) {
        steps.add(new Step.Handle<C>(step));
        return this;
    }

    /**
     * Adds the steps of a preset, the same way as writing them here.
     *
     * @param preset the function that adds the steps and returns the action to continue with
     *
     * @return the action that the preset returns
     *
     * @since 0.4.0
     */
    public Action<C> then(UnaryOperator<Action<C>> preset) {
        return preset.apply(this);
    }

    /**
     * Ends the chain with {@link ItemResult#SUCCESS} when it runs to its end, instead of {@link ItemResult#PASS}.
     *
     * @return this action
     *
     * @since 0.4.0
     */
    public Action<C> success() {
        success = true;
        return this;
    }

    ItemResult execute(C context) {
        int consumption = 0;
        for (Step<C> step : steps) {
            switch (step) {
                case Step.Require<C> requireStep -> {
                    if (!requireStep.condition().test(context)) return ItemResult.FAIL;
                }
                case Step.When<C> whenStep -> {
                    if (!whenStep.condition().test(context)) return ItemResult.PASS;
                }
                case Step.Cooldown<C> cooldownStep -> {
                    if (context.onCooldown()) return ItemResult.FAIL;
                    context.startCooldown(cooldownStep.duration());
                }
                case Step.Consume<C> consumeStep -> {
                    if (!context.canConsume(consumption + consumeStep.amount())) return ItemResult.FAIL;
                    consumption += consumeStep.amount();
                }
                case Step.Run<C> runStep -> runStep.step().accept(context);
                case Step.Handle<C> handleStep -> {
                    ItemResult result = handleStep.step().apply(context);
                    if (result != ItemResult.PASS) return finish(context, consumption, result);
                }
            }
        }
        return finish(context, consumption, success ? ItemResult.SUCCESS : ItemResult.PASS);
    }

    private ItemResult finish(C context, int consumption, ItemResult result) {
        if (result != ItemResult.FAIL && consumption > 0) context.consume(consumption);
        return result;
    }

    private sealed interface Step<T extends ItemContext> {

        record Require<T extends ItemContext>(Predicate<? super T> condition) implements Step<T> {}

        record When<T extends ItemContext>(Predicate<? super T> condition) implements Step<T> {}

        record Cooldown<T extends ItemContext>(@Nullable Duration duration) implements Step<T> {}

        record Consume<T extends ItemContext>(int amount) implements Step<T> {}

        record Run<T extends ItemContext>(Consumer<? super T> step) implements Step<T> {}

        record Handle<T extends ItemContext>(Function<? super T, ItemResult> step) implements Step<T> {}
    }
}
