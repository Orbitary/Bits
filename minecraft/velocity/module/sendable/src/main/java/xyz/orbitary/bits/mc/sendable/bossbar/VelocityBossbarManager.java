/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.bossbar;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;

import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.VelocityReceiver;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.BossbarManager;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.data.BossBarColor;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.data.BossBarOverlay;
import xyz.orbitary.bits.wrapper.Percentage;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class VelocityBossbarManager extends BossbarManager {

    private final Map<UUID, BossBar[]> bossbars = new ConcurrentHashMap<>();

    @Override
    protected void applyBossbar(Receiver receiver, int index, Component content, BossBarColor color, BossBarOverlay overlay, Percentage progress) {
        BossBar[] bars = bossbars.get(receiver.getUniqueId());
        if (bars == null) return;

        BossBar bar = bars[index];
        bar.name(content);
        bar.progress(progress.get());
        bar.color(toAdventureColor(color));
        bar.overlay(toAdventureOverlay(overlay));
    }

    static BossBar.Color toAdventureColor(BossBarColor color) {
        return switch (color) {
            case PINK -> BossBar.Color.PINK;
            case BLUE -> BossBar.Color.BLUE;
            case RED -> BossBar.Color.RED;
            case GREEN -> BossBar.Color.GREEN;
            case YELLOW -> BossBar.Color.YELLOW;
            case PURPLE -> BossBar.Color.PURPLE;
            case WHITE -> BossBar.Color.WHITE;
        };
    }

    static BossBar.Overlay toAdventureOverlay(BossBarOverlay overlay) {
        return switch (overlay) {
            case PROGRESS -> BossBar.Overlay.PROGRESS;
            case NOTCHED_6 -> BossBar.Overlay.NOTCHED_6;
            case NOTCHED_10 -> BossBar.Overlay.NOTCHED_10;
            case NOTCHED_12 -> BossBar.Overlay.NOTCHED_12;
            case NOTCHED_20 -> BossBar.Overlay.NOTCHED_20;
        };
    }

    @Override
    protected void createBossbars(Receiver receiver) {
        if (!(receiver instanceof VelocityReceiver velocityReceiver)) return;

        BossBar[] bars = new BossBar[MAX_BOSSBARS];
        for (int i = 0; i < MAX_BOSSBARS; i++) {
            bars[i] = BossBar.bossBar(Component.empty(), Percentage.ZERO.get(), BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
            velocityReceiver.getAudience().showBossBar(bars[i]);
        }
        bossbars.put(receiver.getUniqueId(), bars);
    }

    @Override
    protected void destroyBossbars(Receiver receiver) {
        BossBar[] bars = bossbars.remove(receiver.getUniqueId());
        if (bars != null && receiver instanceof VelocityReceiver velocityReceiver) {
            for (BossBar bar : bars) velocityReceiver.getAudience().hideBossBar(bar);
        }
    }

}
