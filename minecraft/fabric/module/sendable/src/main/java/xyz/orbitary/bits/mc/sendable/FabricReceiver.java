/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable;

import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;
import java.util.UUID;


/**
 * A wrapper around a server player, allowing us to abstract the platform.
 */
public interface FabricReceiver extends Receiver {

    static FabricReceiver from(final ServerPlayer player) {
        return new FabricReceiver() {
            @Override
            public void sendPackets(Packet<?> packets) {
                player.connection.send(packets);
            }

            @Override
            public void sendPackets(Collection<? extends Packet<?>> packets) {
                packets.forEach(this::sendPackets);
            }

            @Override
            public ServerPlayer getPlayer() {
                return player;
            }

            @Override
            public int hashCode() {
                return getUniqueId().hashCode();
            }

            @Override
            public boolean equals(Object obj) {
                return obj instanceof FabricReceiver other && getUniqueId().equals(other.getUniqueId());
            }
        };
    }

    @Override
    default UUID getUniqueId() {
        return getPlayer().getUUID();
    }

    ServerPlayer getPlayer();

    void sendPackets(final Packet<?> packets);

    default void sendPackets(final Packet<?>... packets) {
        sendPackets(List.of(packets));
    }

    void sendPackets(final Collection<? extends Packet<?>> packets);

}
