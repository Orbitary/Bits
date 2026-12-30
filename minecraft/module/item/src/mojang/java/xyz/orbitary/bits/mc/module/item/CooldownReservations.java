/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds the cooldowns that uses started in this tick. A reservation blocks further uses at once, but vanilla's
 * cooldown is set only by {@link #flush} at the end of the tick, because vanilla checks the cooldown after the use
 * event has run.
 *
 * @since 0.4.0
 */
public final class CooldownReservations {
    private final Map<UUID, Map<Identifier, Integer>> reservations = new ConcurrentHashMap<>();

    private CooldownReservations() {}

    /**
     * @return a set of reservations with none held
     *
     * @since 0.4.0
     */
    public static CooldownReservations of() {
        return new CooldownReservations();
    }

    /**
     * @param player the player who holds the reservation
     * @param group  the cooldown group, as {@link ItemCooldowns#getCooldownGroup} reports it
     *
     * @return whether the player holds a reservation for the group
     *
     * @since 0.4.0
     */
    public boolean reserved(UUID player, Identifier group) {
        Map<Identifier, Integer> groups = reservations.get(player);
        return groups != null && groups.containsKey(group);
    }

    /**
     * Reserves a cooldown for a group until the end of the tick.
     *
     * @param player the player who started the cooldown
     * @param group  the cooldown group, read when the cooldown starts
     * @param ticks  the length of the cooldown in server ticks, converted by the caller from the current tick rate
     *
     * @since 0.4.0
     */
    public void reserve(UUID player, Identifier group, int ticks) {
        reservations.computeIfAbsent(player, _ -> new ConcurrentHashMap<>()).put(group, ticks);
    }

    /**
     * Sets the vanilla cooldowns of the player's reservations and drops them. Call once per player at the end of each
     * tick.
     *
     * @param player    the player whose reservations are set
     * @param cooldowns the vanilla cooldowns of that player
     *
     * @since 0.4.0
     */
    public void flush(UUID player, ItemCooldowns cooldowns) {
        Map<Identifier, Integer> groups = reservations.remove(player);
        if (groups != null) groups.forEach((group, ticks) -> cooldowns.addCooldown(group, ticks));
    }

    /**
     * Drops the reservations of a player without setting vanilla cooldowns, for example when the player leaves.
     *
     * @param player the player to forget
     *
     * @since 0.4.0
     */
    public void clear(UUID player) {
        reservations.remove(player);
    }
}
