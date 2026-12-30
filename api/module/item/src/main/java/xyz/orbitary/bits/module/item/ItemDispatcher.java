/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;
import xyz.orbitary.bits.log.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Runs the handlers of an item for one use. The trigger's own handlers run first, then those of its parents, breadth first,
 * each trigger once. Handlers of one trigger run in the order they were registered.
 *
 * @since 0.4.0
 */
public final class ItemDispatcher {

    private ItemDispatcher() {}

    /**
     * Runs the handlers for a use until one of them does not pass. An exception in a handler is logged and counts as
     * {@link ItemResult#FAIL}.
     *
     * @param definition the definition whose handlers run
     * @param trigger    the kind of use that the platform reported
     * @param context    what the handlers know about the use
     * @param <C>        the context type of the trigger
     *
     * @return the result of the dispatch and whether the platform must block vanilla
     *
     * @since 0.4.0
     */
    public static <C extends ItemContext> Outcome dispatch(ItemDefinition<?> definition, Trigger<C> trigger, C context) {
        boolean handled = false;
        for (Trigger<?> current : order(trigger)) {
            for (ItemDefinition.Handler<?> handler : definition.handlers()) {
                if (!handler.trigger().key().equals(current.key())) continue;
                handled = true;
                ItemResult result = run(handler, context);
                if (result != ItemResult.PASS) return new Outcome(result, true);
            }
        }
        return new Outcome(ItemResult.PASS, trigger.claimsVanilla() && handled);
    }

    private static List<Trigger<?>> order(Trigger<?> trigger) {
        List<Trigger<?>> order = new ArrayList<>();
        Set<Key> seen = new HashSet<>();
        Deque<Trigger<?>> queue = new ArrayDeque<>();
        queue.add(trigger);
        while (!queue.isEmpty()) {
            Trigger<?> current = queue.poll();
            if (!seen.add(current.key())) continue;
            order.add(current);
            queue.addAll(current.parents());
        }
        return order;
    }

    private static <C extends ItemContext> ItemResult run(ItemDefinition.Handler<?> handler, C context) {
        try {
            return execute(handler, context);
        } catch (RuntimeException exception) {
            Logger.exception("Item " + context.item().id() + " failed on trigger " + handler.trigger().key(), exception);
            return ItemResult.FAIL;
        }
    }

    @SuppressWarnings("unchecked")
    private static <C extends ItemContext> ItemResult execute(ItemDefinition.Handler<?> handler, C context) {
        if (!handler.trigger().context().isInstance(context)) {
            throw new IllegalArgumentException("The context " + context.getClass().getName() + " does not fit the trigger " + handler.trigger().key());
        }
        return ((ItemDefinition.Handler<C>) handler).action().apply(new Action<>()).execute(context);
    }

    /**
     * The outcome of a dispatch. A caller swings the hand when {@link ItemResult#SUCCESS} comes from a click trigger.
     *
     * @param result        the result of the first handler that did not pass, or {@link ItemResult#PASS}
     * @param blocksVanilla whether the platform must cancel the vanilla use
     *
     * @since 0.4.0
     */
    public record Outcome(ItemResult result, boolean blocksVanilla) {}
}
