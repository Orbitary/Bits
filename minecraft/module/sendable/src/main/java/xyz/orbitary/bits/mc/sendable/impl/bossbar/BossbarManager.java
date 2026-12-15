/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.impl.bossbar;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

import xyz.orbitary.bits.Bits;
import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.SendableFilter;
import xyz.orbitary.bits.mc.sendable.SendableManager;
import xyz.orbitary.bits.mc.sendable.collection.WeakStorage;
import xyz.orbitary.bits.mc.sendable.impl.SendableHandle;
import xyz.orbitary.bits.mc.sendable.impl.SendableState;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.data.BossBarColor;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.data.BossBarOverlay;
import xyz.orbitary.bits.wrapper.Percentage;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public abstract class BossbarManager extends SendableManager<AbstractBossbar> {
    public static final Key BOSSBAR_INDEX = Bits.key("bossbar_index");

    protected static final int MAX_BOSSBARS = 10; // Arbitrary limit for allowed bossbars

    private record BossbarState(Component content, BossBarColor color, BossBarOverlay overlay, Percentage progress) {}

    private final Map<UUID, BossbarState[]> lastStates = new ConcurrentHashMap<>();

    protected BossbarManager() {}

    @Override
    protected final void render(Receiver receiver, WeakStorage<? extends AbstractBossbar> storage) {
        BossbarState[] last = lastStates.get(receiver.getUniqueId());
        if (last == null) return;

        for (int i = 0; i < MAX_BOSSBARS; i++) {
            SendableHandle<? extends AbstractBossbar> handle = storage.getFirst(SendableFilter.withData(BOSSBAR_INDEX, i)).orElse(null);

            BossbarState state;
            if (handle == null) {
                state = blankState();
            } else {
                SendableState handleState = handle.state(receiver);
                state = new BossbarState(
                  handle.definition().content(handleState),
                  handle.definition().color(handleState),
                  handle.definition().overlay(handleState),
                  handle.definition().progress(handleState)
                );
            }

            if (state.equals(last[i])) continue;
            last[i] = state;

            applyBossbar(receiver, i, state.content(), state.color(), state.overlay(), state.progress());
        }
    }

    protected abstract void applyBossbar(Receiver receiver, int index, Component content, BossBarColor color, BossBarOverlay overlay, Percentage progress);

    protected void createBossbars(Receiver receiver) {}

    protected void destroyBossbars(Receiver receiver) {}

    @Override
    protected final void startupReceiver(Receiver receiver) {
        super.startupReceiver(receiver);

        BossbarState[] states = new BossbarState[MAX_BOSSBARS];
        Arrays.fill(states, blankState());
        lastStates.put(receiver.getUniqueId(), states);

        createBossbars(receiver);
    }

    @Override
    protected final void shutdownReceiver(Receiver receiver) {
        super.shutdownReceiver(receiver);
        lastStates.remove(receiver.getUniqueId());
        destroyBossbars(receiver);
    }

    private static BossbarState blankState() {
        return new BossbarState(Component.empty(), BossBarColor.DEFAULT, BossBarOverlay.DEFAULT, Percentage.ZERO);
    }

}
