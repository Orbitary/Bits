/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xyz.orbitary.bits.log.Logger;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemDispatcherTest {
    private final List<Throwable> exceptions = new ArrayList<>();
    private final List<String> calls = new ArrayList<>();

    @BeforeEach
    void installLogger() {
        new Logger(Logger.LogFlags.defaultFlags()) {
            @Override
            public org.slf4j.Logger slf4j() {
                return org.slf4j.helpers.NOPLogger.NOP_LOGGER;
            }

            @Override
            protected void debugInternal(String msg) {}

            @Override
            protected void successInternal(String msg) {}

            @Override
            protected void infoInternal(String msg) {}

            @Override
            protected void warningInternal(String msg) {}

            @Override
            protected void errorInternal(String msg) {}

            @Override
            protected void exceptionInternal(String msg, Throwable throwable) {
                exceptions.add(throwable);
            }
        }.set();
    }

    @Test
    void mostSpecificTriggerRunsFirstThenRegistrationOrder() {
        var root = trigger("test:root", false, List.of());
        var child = trigger("test:child", false, List.of(root));
        var definition = new Definition();
        definition.on(root, action -> action.run(context -> calls.add("root")));
        definition.on(child, action -> action.run(context -> calls.add("child-a")));
        definition.on(child, action -> action.run(context -> calls.add("child-b")));

        dispatch(definition, child, context(0));

        assertEquals(List.of("child-a", "child-b", "root"), calls);
    }

    @Test
    void passReachesParentHandlers() {
        var root = trigger("test:root", false, List.of());
        var child = trigger("test:child", false, List.of(root));
        var definition = new Definition();
        definition.on(child, action -> action.run(context -> calls.add("child")));
        definition.on(root, action -> action.success());

        var outcome = dispatch(definition, child, context(0));

        assertEquals(ItemResult.SUCCESS, outcome.result());
        assertEquals(List.of("child"), calls);
    }

    @Test
    void successStopsDispatch() {
        var root = trigger("test:root", false, List.of());
        var child = trigger("test:child", false, List.of(root));
        var definition = new Definition();
        definition.on(child, action -> action.success());
        definition.on(root, action -> action.run(context -> calls.add("root")));

        var outcome = dispatch(definition, child, context(0));

        assertEquals(ItemResult.SUCCESS, outcome.result());
        assertTrue(outcome.blocksVanilla());
        assertEquals(List.of(), calls);
    }

    @Test
    void failStopsDispatch() {
        var root = trigger("test:root", false, List.of());
        var child = trigger("test:child", false, List.of(root));
        var definition = new Definition();
        definition.on(child, action -> action.require(context -> false));
        definition.on(root, action -> action.run(context -> calls.add("root")));

        var outcome = dispatch(definition, child, context(0));

        assertEquals(ItemResult.FAIL, outcome.result());
        assertTrue(outcome.blocksVanilla());
        assertEquals(List.of(), calls);
    }

    @Test
    void parentReachedThroughTwoPathsRunsOnce() {
        var root = trigger("test:root", false, List.of());
        var left = trigger("test:left", false, List.of(root));
        var right = trigger("test:right", false, List.of(root));
        var child = trigger("test:child", false, List.of(left, right));
        var definition = new Definition();
        definition.on(root, action -> action.run(context -> calls.add("root")));

        var outcome = dispatch(definition, child, context(0));

        assertEquals(ItemResult.PASS, outcome.result());
        assertEquals(List.of("root"), calls);
    }

    @Test
    void claimsVanillaBlocksWhenAHandlerPasses() {
        var click = trigger("test:click", true, List.of());
        var definition = new Definition();
        definition.on(click, action -> action.when(context -> false));

        var outcome = dispatch(definition, click, context(0));

        assertEquals(ItemResult.PASS, outcome.result());
        assertTrue(outcome.blocksVanilla());
    }

    @Test
    void claimsVanillaWithoutHandlerDoesNotBlock() {
        var click = trigger("test:click", true, List.of());

        var outcome = dispatch(new Definition(), click, context(0));

        assertEquals(ItemResult.PASS, outcome.result());
        assertFalse(outcome.blocksVanilla());
    }

    @Test
    void handlerWithoutClaimDoesNotBlockOnPass() {
        var click = trigger("test:click", false, List.of());
        var definition = new Definition();
        definition.on(click, action -> action.when(context -> false));

        var outcome = dispatch(definition, click, context(0));

        assertEquals(ItemResult.PASS, outcome.result());
        assertFalse(outcome.blocksVanilla());
    }

    @Test
    void exceptionIsLoggedFailsAndConsumesNothing() {
        var click = trigger("test:click", false, List.of());
        var definition = new Definition();
        var failure = new IllegalStateException("boom");
        definition.on(click, action -> action.consume(1).run(context -> {
            throw failure;
        }));
        definition.on(click, action -> action.run(context -> calls.add("second")));
        var context = context(1);

        var outcome = dispatch(definition, click, context);

        assertEquals(ItemResult.FAIL, outcome.result());
        assertTrue(outcome.blocksVanilla());
        assertEquals(0, context.consumed);
        assertEquals(List.of(), calls);
        assertEquals(1, exceptions.size());
        assertSame(failure, exceptions.getFirst());
    }

    @Test
    void secondUseInSameTickOnCooldownFails() {
        var click = trigger("test:click", false, List.of());
        var definition = new Definition();
        definition.on(click, action -> action.cooldown().run(context -> calls.add("use")));
        var context = context(0);

        var first = dispatch(definition, click, context);
        var second = dispatch(definition, click, context);

        assertEquals(ItemResult.PASS, first.result());
        assertEquals(ItemResult.FAIL, second.result());
        assertEquals(List.of("use"), calls);
        assertTrue(context.cooldown);
    }

    @Test
    void consumeTakesItemsOnlyWhenChainSucceeds() {
        var click = trigger("test:click", false, List.of());
        var definition = new Definition();
        definition.on(click, action -> action.consume(1).require(context -> false));
        var context = context(1);

        var outcome = dispatch(definition, click, context);

        assertEquals(ItemResult.FAIL, outcome.result());
        assertEquals(0, context.consumed);
        assertEquals(1, context.stack);
    }

    @Test
    void consumeTakesItemsWhenChainSucceeds() {
        var click = trigger("test:click", false, List.of());
        var definition = new Definition();
        definition.on(click, action -> action.consume(1).run(context -> calls.add("use")).success());
        var context = context(1);

        var outcome = dispatch(definition, click, context);

        assertEquals(ItemResult.SUCCESS, outcome.result());
        assertEquals(1, context.consumed);
        assertEquals(0, context.stack);
        assertEquals(List.of("use"), calls);
    }

    private static Trigger<Context> trigger(String key, boolean claimsVanilla, List<Trigger<? super Context>> parents) {
        return new Trigger<>(Key.key(key), Context.class, claimsVanilla, parents);
    }

    private static Context context(int stack) {
        var item = new CustomItem<Definition>() {
            @Override
            protected void define(Definition definition) {}
        };
        item.bind(Key.key("test:item"));
        return new Context(item, stack);
    }

    private static ItemDispatcher.Outcome dispatch(Definition definition, Trigger<Context> trigger, Context context) {
        return ItemDispatcher.dispatch(definition, trigger, context);
    }

    private static final class Definition extends ItemDefinition<Definition> {}

    private static final class Context implements ItemContext {
        private final CustomItem<?> item;
        private int stack;
        private int consumed;
        private boolean cooldown;

        private Context(CustomItem<?> item, int stack) {
            this.item = item;
            this.stack = stack;
        }

        @Override
        public CustomItem<?> item() {
            return item;
        }

        @Override
        public ItemSlot slot() {
            return ItemSlot.MAIN_HAND;
        }

        @Override
        public UUID holder() {
            return new UUID(0, 0);
        }

        @Override
        public boolean onCooldown() {
            return cooldown;
        }

        @Override
        public void startCooldown(@Nullable Duration duration) {
            cooldown = true;
        }

        @Override
        public boolean canConsume(int amount) {
            return stack >= amount;
        }

        @Override
        public void consume(int amount) {
            stack -= amount;
            consumed += amount;
        }
    }
}
