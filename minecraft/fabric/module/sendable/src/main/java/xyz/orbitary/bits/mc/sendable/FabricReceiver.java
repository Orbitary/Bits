/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable;

import net.kyori.adventure.text.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;

import xyz.orbitary.bits.mc.sendable.mojang.MojangReceiver;

import java.util.Collection;
import java.util.UUID;


/**
 * A wrapper around a server player, allowing us to abstract the platform.
 */
public interface FabricReceiver extends MojangReceiver {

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

    @Override
    default net.minecraft.network.chat.Component asVanilla(Component component) {
        return FabricComponents.asVanilla(component);
    }

    ServerPlayer getPlayer();

}
