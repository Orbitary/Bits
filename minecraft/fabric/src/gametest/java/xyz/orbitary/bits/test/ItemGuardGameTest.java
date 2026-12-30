/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import xyz.orbitary.bits.mc.module.item.ClickGuard;
import xyz.orbitary.bits.mc.module.item.CooldownReservations;

import java.util.UUID;

public final class ItemGuardGameTest {

    @GameTest
    public void blockClickThenUseInSameTickIsSkipped(GameTestHelper helper) {
        ClickGuard guard = ClickGuard.of();
        UUID player = UUID.randomUUID();
        guard.click(player, InteractionHand.MAIN_HAND, 5L);
        helper.assertTrue(guard.skipUse(player, InteractionHand.MAIN_HAND, 5L), "a use after a block click is skipped");
        helper.assertFalse(guard.skipUse(player, InteractionHand.MAIN_HAND, 5L), "a second use is not skipped");
        helper.succeed();
    }

    @GameTest
    public void blockClickThenUseInNextTickIsNotSkipped(GameTestHelper helper) {
        ClickGuard guard = ClickGuard.of();
        UUID player = UUID.randomUUID();
        guard.click(player, InteractionHand.MAIN_HAND, 5L);
        helper.assertFalse(guard.skipUse(player, InteractionHand.MAIN_HAND, 6L), "a use in the next tick is kept");
        helper.succeed();
    }

    @GameTest
    public void mainAndOffHandClicksSkipTheirOwnUses(GameTestHelper helper) {
        ClickGuard guard = ClickGuard.of();
        UUID player = UUID.randomUUID();
        guard.click(player, InteractionHand.MAIN_HAND, 5L);
        guard.click(player, InteractionHand.OFF_HAND, 5L);
        helper.assertTrue(guard.skipUse(player, InteractionHand.MAIN_HAND, 5L), "the main hand use is skipped");
        helper.assertTrue(guard.skipUse(player, InteractionHand.OFF_HAND, 5L), "the off hand use is skipped");

        UUID other = UUID.randomUUID();
        guard.click(other, InteractionHand.MAIN_HAND, 5L);
        helper.assertFalse(guard.skipUse(other, InteractionHand.OFF_HAND, 5L), "a click skips only its own hand");
        helper.succeed();
    }

    @GameTest
    public void skippedClickStillCountsAsClickInItsTick(GameTestHelper helper) {
        ClickGuard guard = ClickGuard.of();
        UUID player = UUID.randomUUID();
        guard.click(player, InteractionHand.MAIN_HAND, 5L);
        helper.assertTrue(guard.skipUse(player, InteractionHand.MAIN_HAND, 5L), "the use is skipped");
        helper.assertTrue(guard.clickedThisTick(player, 5L), "the click still counts in its tick");
        helper.assertFalse(guard.clickedThisTick(player, 6L), "the click does not count in the next tick");
        helper.succeed();
    }

    @GameTest
    public void reservationIsCooldownAtOnceAndVanillaAtFlush(GameTestHelper helper) {
        CooldownReservations reservations = CooldownReservations.of();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack paper = new ItemStack(Items.PAPER);
        Identifier group = player.getCooldowns().getCooldownGroup(paper);
        reservations.reserve(player.getUUID(), group, 20);
        helper.assertTrue(reservations.reserved(player.getUUID(), group), "the group is reserved at once");
        helper.assertFalse(player.getCooldowns().isOnCooldown(paper), "vanilla waits for the end of the tick");
        reservations.flush(player.getUUID(), player.getCooldowns());
        helper.assertTrue(player.getCooldowns().isOnCooldown(paper), "vanilla cooldown is set at the flush");
        helper.assertFalse(reservations.reserved(player.getUUID(), group), "the flush drops the reservation");
        helper.succeed();
    }

    @GameTest
    public void twoReservationsInOneTickAreBothFlushed(GameTestHelper helper) {
        CooldownReservations reservations = CooldownReservations.of();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack paper = new ItemStack(Items.PAPER);
        ItemStack stick = new ItemStack(Items.STICK);
        Identifier paperGroup = player.getCooldowns().getCooldownGroup(paper);
        Identifier stickGroup = player.getCooldowns().getCooldownGroup(stick);
        reservations.reserve(player.getUUID(), paperGroup, 20);
        reservations.reserve(player.getUUID(), stickGroup, 3);
        helper.assertTrue(reservations.reserved(player.getUUID(), paperGroup), "the first reservation holds");
        helper.assertTrue(reservations.reserved(player.getUUID(), stickGroup), "the second reservation holds");
        reservations.flush(player.getUUID(), player.getCooldowns());
        helper.assertTrue(player.getCooldowns().isOnCooldown(paper), "the first cooldown is set");
        helper.assertTrue(player.getCooldowns().isOnCooldown(stick), "the second cooldown is set");
        helper.succeed();
    }

    @GameTest
    public void clearingAPlayerDropsTheirReservationsAndClicks(GameTestHelper helper) {
        ClickGuard guard = ClickGuard.of();
        CooldownReservations reservations = CooldownReservations.of();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack paper = new ItemStack(Items.PAPER);
        Identifier group = player.getCooldowns().getCooldownGroup(paper);
        guard.click(player.getUUID(), InteractionHand.MAIN_HAND, 5L);
        reservations.reserve(player.getUUID(), group, 20);
        guard.clear(player.getUUID());
        reservations.clear(player.getUUID());
        helper.assertFalse(guard.clickedThisTick(player.getUUID(), 5L), "the clicks are dropped");
        helper.assertFalse(reservations.reserved(player.getUUID(), group), "the reservation is dropped");
        reservations.flush(player.getUUID(), player.getCooldowns());
        helper.assertFalse(player.getCooldowns().isOnCooldown(paper), "a dropped reservation sets no cooldown");
        helper.succeed();
    }
}
