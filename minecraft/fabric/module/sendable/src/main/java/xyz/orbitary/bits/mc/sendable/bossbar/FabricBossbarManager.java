/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.bossbar;

import net.kyori.adventure.text.Component;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.world.BossEvent;

import xyz.orbitary.bits.Bits;
import xyz.orbitary.bits.mc.sendable.FabricComponents;
import xyz.orbitary.bits.mc.sendable.FabricReceiver;
import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.BossbarManager;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.data.BossBarColor;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.data.BossBarOverlay;
import xyz.orbitary.bits.wrapper.Percentage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class FabricBossbarManager extends BossbarManager {

    private final ConcurrentHashMap<UUID, ConcurrentHashMap<Integer, BossEvent>> bossbarIds = new ConcurrentHashMap<>();

    @Override
    protected void applyBossbar(Receiver receiver, int index, Component content, BossBarColor color, BossBarOverlay overlay, Percentage progress) {
        if (!(receiver instanceof FabricReceiver fabricReceiver)) return;

        BossEvent bossEvent = getBossEvent(fabricReceiver.getUniqueId(), index).orElse(null);
        if (bossEvent == null) return; // Should never happen, we check just in case.

        net.minecraft.network.chat.Component nmsComponent = FabricComponents.asVanilla(content);
        BossEvent.BossBarColor nmsColor = switch (color) {
            case PINK -> BossEvent.BossBarColor.PINK;
            case BLUE -> BossEvent.BossBarColor.BLUE;
            case RED -> BossEvent.BossBarColor.RED;
            case GREEN -> BossEvent.BossBarColor.GREEN;
            case YELLOW -> BossEvent.BossBarColor.YELLOW;
            case PURPLE -> BossEvent.BossBarColor.PURPLE;
            case WHITE -> BossEvent.BossBarColor.WHITE;
        };
        BossEvent.BossBarOverlay nmsOverlay = switch (overlay) {
            case PROGRESS -> BossEvent.BossBarOverlay.PROGRESS;
            case NOTCHED_6 -> BossEvent.BossBarOverlay.NOTCHED_6;
            case NOTCHED_10 -> BossEvent.BossBarOverlay.NOTCHED_10;
            case NOTCHED_12 -> BossEvent.BossBarOverlay.NOTCHED_12;
            case NOTCHED_20 -> BossEvent.BossBarOverlay.NOTCHED_20;
        };
        float nmsProgress = progress.get();

        List<Packet<?>> packets = new ArrayList<>();

        boolean hasNameChanged = false;
        boolean hasStyleChanged = false;
        boolean hasProgressChanged = false;

        if (!bossEvent.getName().equals(nmsComponent)) {
            bossEvent.setName(nmsComponent);
            hasNameChanged = true;
        }

        if (bossEvent.getColor() != nmsColor) {
            bossEvent.setColor(nmsColor);
            hasStyleChanged = true;
        }

        if (bossEvent.getOverlay() != nmsOverlay) {
            bossEvent.setOverlay(nmsOverlay);
            hasStyleChanged = true;
        }

        if (bossEvent.getProgress() != nmsProgress) {
            bossEvent.setProgress(nmsProgress);
            hasProgressChanged = true;
        }

        if (hasNameChanged) packets.add(ClientboundBossEventPacket.createUpdateNamePacket(bossEvent));
        if (hasStyleChanged) packets.add(ClientboundBossEventPacket.createUpdateStylePacket(bossEvent));
        if (hasProgressChanged) packets.add(ClientboundBossEventPacket.createUpdateProgressPacket(bossEvent));

        fabricReceiver.sendPackets(packets);
    }

    private Optional<BossEvent> getBossEvent(UUID uuid, int index) {
        ConcurrentHashMap<Integer, BossEvent> bossEvents = bossbarIds.get(uuid);
        if (bossEvents == null) return Optional.empty();
        return Optional.ofNullable(bossEvents.get(index));
    }

    @Override
    protected void createBossbars(Receiver receiver) {
        if (!(receiver instanceof FabricReceiver fabricReceiver)) return;

        Map<Integer, BossEvent> bossEvents = new ConcurrentHashMap<>();

        for (int i = 0; i < MAX_BOSSBARS; i++) {
            BossEvent bossEvent = new CustomBossEvent(UUID.randomUUID(), Identifier.parse(Bits.key("bossbar_" + i).toString()), CommonComponents.EMPTY, () -> {});
            fabricReceiver.sendPackets(ClientboundBossEventPacket.createAddPacket(bossEvent));

            bossEvents.put(i, bossEvent);
        }

        bossbarIds.put(fabricReceiver.getUniqueId(), new ConcurrentHashMap<>(bossEvents));
    }

    @Override
    protected void destroyBossbars(Receiver receiver) {
        bossbarIds.remove(receiver.getUniqueId());
    }

}
