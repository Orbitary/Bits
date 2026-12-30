/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.minecraft.world.InteractionHand;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers the block and entity clicks of each player, per hand and tick. When no handler takes a block or entity
 * click, the client sends a use-item packet in the same tick, and that use must not run the item's right click a second
 * time. Each click skips at most one such use.
 *
 * @since 0.4.0
 */
public final class ClickGuard {
    private static final int HANDS = InteractionHand.values().length;
    private final Map<UUID, Click[]> clicks = new ConcurrentHashMap<>();

    private ClickGuard() {}

    /**
     * @return a guard with no clicks recorded
     *
     * @since 0.4.0
     */
    public static ClickGuard of() {
        return new ClickGuard();
    }

    /**
     * Records a block or entity click.
     *
     * @param player the player who clicked
     * @param hand   the hand that clicked
     * @param tick   the server tick of the click
     *
     * @since 0.4.0
     */
    public void click(UUID player, InteractionHand hand, long tick) {
        clicks.computeIfAbsent(player, _ -> new Click[HANDS])[hand.ordinal()] = new Click(tick, true);
    }

    /**
     * Takes the skip of a use-item that follows a click on the same hand in the same tick. A later call for the same
     * click returns {@code false}.
     *
     * @param player the player who used the item
     * @param hand   the hand that used the item
     * @param tick   the server tick of the use
     *
     * @return whether the handlers of this use must not run
     *
     * @since 0.4.0
     */
    public boolean skipUse(UUID player, InteractionHand hand, long tick) {
        Click[] marks = clicks.get(player);
        if (marks == null) return false;
        Click mark = marks[hand.ordinal()];
        if (mark == null || mark.tick() != tick || !mark.skippable()) return false;
        marks[hand.ordinal()] = new Click(tick, false);
        return true;
    }

    /**
     * Tells whether the player clicked a block or an entity in this tick with either hand, whether or not its use
     * was skipped.
     *
     * @param player the player to check
     * @param tick   the server tick to check
     *
     * @return whether a block or entity click happened in this tick
     *
     * @since 0.4.0
     */
    public boolean clickedThisTick(UUID player, long tick) {
        Click[] marks = clicks.get(player);
        return marks != null && Arrays.stream(marks).anyMatch(mark -> mark != null && mark.tick() == tick);
    }

    /**
     * Forgets the clicks of a player, for example when the player leaves.
     *
     * @param player the player to forget
     *
     * @since 0.4.0
     */
    public void clear(UUID player) {
        clicks.remove(player);
    }

    private record Click(long tick, boolean skippable) {}
}
