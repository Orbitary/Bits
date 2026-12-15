/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.title;

import net.kyori.adventure.title.Title;

import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.VelocityReceiver;
import xyz.orbitary.bits.mc.sendable.collection.WeakStorage;
import xyz.orbitary.bits.mc.sendable.impl.SendableHandle;
import xyz.orbitary.bits.mc.sendable.impl.SendableState;
import xyz.orbitary.bits.mc.sendable.impl.title.AbstractTitle;
import xyz.orbitary.bits.mc.sendable.impl.title.TitleManager;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class VelocityTitleManager extends TitleManager {
    private final Map<UUID, Boolean> hasActiveTitle = new ConcurrentHashMap<>();

    @Override
    protected void render(Receiver receiver, WeakStorage<? extends AbstractTitle> storage) {
        if (!(receiver instanceof VelocityReceiver velocityReceiver)) return;

        UUID uuid = receiver.getUniqueId();
        List<? extends SendableHandle<? extends AbstractTitle>> titles = storage.getAll();
        if (titles.isEmpty()) {
            if (Boolean.TRUE.equals(hasActiveTitle.put(uuid, false))) {
                velocityReceiver.getAudience().clearTitle();
            }
            return;
        }
        hasActiveTitle.put(uuid, true);
        SendableHandle<? extends AbstractTitle> handle = titles.getFirst();

        SendableState state = handle.state(receiver);

        velocityReceiver.getAudience().showTitle(Title.title(
          handle.definition().title(state),
          handle.definition().subtitle(state),
          handle.definition().getTimes(state)
        ));
    }

    @Override
    protected void shutdownReceiver(Receiver receiver) {
        super.shutdownReceiver(receiver);
        hasActiveTitle.remove(receiver.getUniqueId());
    }

}
