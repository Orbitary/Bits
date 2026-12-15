/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.impl.tablist;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

import xyz.orbitary.bits.Bits;
import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.SendableFilter;
import xyz.orbitary.bits.mc.sendable.SendableManager;
import xyz.orbitary.bits.mc.sendable.collection.WeakStorage;
import xyz.orbitary.bits.mc.sendable.impl.SendableHandle;
import xyz.orbitary.bits.mc.sendable.impl.SendableState;
import xyz.orbitary.bits.mc.sendable.impl.tablist.data.TablistPosition;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public abstract class TablistManager extends SendableManager<AbstractTablist> {
    public static final Key TABLIST_INDEX = Bits.key("tablist_index");

    private final Map<UUID, Component> lastHeader = new ConcurrentHashMap<>();
    private final Map<UUID, Component> lastFooter = new ConcurrentHashMap<>();

    protected TablistManager() {}

    @Override
    protected final void render(Receiver receiver, WeakStorage<? extends AbstractTablist> storage) {
        Map<TablistPosition, Component> positionContentMap = new EnumMap<>(TablistPosition.class);

        for (TablistPosition value : TablistPosition.values()) {
            Component content = Component.empty();

            SendableHandle<? extends AbstractTablist> handle = storage.getFirst(SendableFilter.withData(TABLIST_INDEX, value)).orElse(null);
            if (handle != null) {
                SendableState state = handle.state(receiver);
                content = Objects.requireNonNullElse(handle.definition().content(state), Component.empty());
            }

            positionContentMap.put(value, content);
        }

        UUID uuid = receiver.getUniqueId();
        Component header = Objects.requireNonNull(positionContentMap.get(TablistPosition.HEADER));
        Component footer = Objects.requireNonNull(positionContentMap.get(TablistPosition.FOOTER));

        if (Objects.equals(header, lastHeader.get(uuid)) && Objects.equals(footer, lastFooter.get(uuid))) return;

        lastHeader.put(uuid, header);
        lastFooter.put(uuid, footer);

        sendTablist(receiver, header, footer);
    }

    protected abstract void sendTablist(Receiver receiver, Component header, Component footer);

    @Override
    protected void shutdownReceiver(Receiver receiver) {
        super.shutdownReceiver(receiver);
        lastHeader.remove(receiver.getUniqueId());
        lastFooter.remove(receiver.getUniqueId());
    }

}
