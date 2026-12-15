/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.impl.title;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;

import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.SendableManager;
import xyz.orbitary.bits.mc.sendable.collection.WeakStorage;
import xyz.orbitary.bits.mc.sendable.impl.SendableHandle;
import xyz.orbitary.bits.mc.sendable.impl.SendableState;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public abstract class TitleManager extends SendableManager<AbstractTitle> {
    private final Map<UUID, Boolean> hasActiveTitle = new ConcurrentHashMap<>();

    protected TitleManager() {}

    @Override
    protected final void render(Receiver receiver, WeakStorage<? extends AbstractTitle> storage) {
        UUID uuid = receiver.getUniqueId();
        List<? extends SendableHandle<? extends AbstractTitle>> titles = storage.getAll();
        if (titles.isEmpty()) {
            if (Boolean.TRUE.equals(hasActiveTitle.put(uuid, false))) {
                clearTitle(receiver);
            }
            return;
        }
        hasActiveTitle.put(uuid, true);
        SendableHandle<? extends AbstractTitle> handle = titles.getFirst();

        SendableState state = handle.state(receiver);

        sendTitle(
          receiver,
          handle.definition().title(state),
          handle.definition().subtitle(state),
          handle.definition().getTimes(state)
        );
    }

    protected abstract void sendTitle(Receiver receiver, Component title, Component subtitle, Title.Times times);

    protected abstract void clearTitle(Receiver receiver);

    @Override
    protected void shutdownReceiver(Receiver receiver) {
        super.shutdownReceiver(receiver);
        hasActiveTitle.remove(receiver.getUniqueId());
    }

}
