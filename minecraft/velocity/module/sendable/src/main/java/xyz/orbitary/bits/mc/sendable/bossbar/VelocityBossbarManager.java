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
import xyz.orbitary.bits.mc.sendable.SendableFilter;
import xyz.orbitary.bits.mc.sendable.VelocityReceiver;
import xyz.orbitary.bits.mc.sendable.collection.WeakStorage;
import xyz.orbitary.bits.mc.sendable.impl.SendableHandle;
import xyz.orbitary.bits.mc.sendable.impl.SendableState;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.AbstractBossbar;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.BossbarManager;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.data.BossBarColor;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.data.BossBarOverlay;
import xyz.orbitary.bits.wrapper.Percentage;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class VelocityBossbarManager extends BossbarManager {
    private static final int MAX_BOSSBARS = 10; // Arbitrary limit for allowed bossbars

    private final Map<UUID, BossBar[]> bossbars = new ConcurrentHashMap<>();

    @Override
    protected void render(Receiver receiver, WeakStorage<? extends AbstractBossbar> storage) {
        if (!(receiver instanceof VelocityReceiver velocityReceiver)) return;

        BossBar[] bars = bossbars.get(receiver.getUniqueId());
        if (bars == null) return;

        for (int i = 0; i < MAX_BOSSBARS; i++) {
            SendableHandle<? extends AbstractBossbar> handle = storage.getFirst(SendableFilter.withData(BOSSBAR_INDEX, i)).orElse(null);
            BossBar bar = bars[i];
            if (handle == null) {
                if (!bar.name().equals(Component.empty())) bar.name(Component.empty());
                if (bar.progress() != Percentage.ZERO.get()) bar.progress(Percentage.ZERO.get());
                continue;
            }

            SendableState state = handle.state(receiver);
            Component content = handle.definition().content(state);
            if (!bar.name().equals(content)) bar.name(content);
            float progress = handle.definition().progress(state).get();
            if (bar.progress() != progress) bar.progress(progress);
            BossBar.Color color = toAdventureColor(handle.definition().color(state));
            if (bar.color() != color) bar.color(color);
            BossBar.Overlay overlay = toAdventureOverlay(handle.definition().overlay(state));
            if (bar.overlay() != overlay) bar.overlay(overlay);
        }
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
    protected void startupReceiver(Receiver receiver) {
        super.startupReceiver(receiver);
        if (!(receiver instanceof VelocityReceiver velocityReceiver)) return;

        BossBar[] bars = new BossBar[MAX_BOSSBARS];
        for (int i = 0; i < MAX_BOSSBARS; i++) {
            bars[i] = BossBar.bossBar(Component.empty(), Percentage.ZERO.get(), BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
            velocityReceiver.getAudience().showBossBar(bars[i]);
        }
        bossbars.put(receiver.getUniqueId(), bars);
    }

    @Override
    protected void shutdownReceiver(Receiver receiver) {
        super.shutdownReceiver(receiver);
        BossBar[] bars = bossbars.remove(receiver.getUniqueId());
        if (bars != null && receiver instanceof VelocityReceiver velocityReceiver) {
            for (BossBar bar : bars) velocityReceiver.getAudience().hideBossBar(bar);
        }
    }

}
