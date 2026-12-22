/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.mojang;

import net.kyori.adventure.text.Component;
import net.minecraft.network.protocol.Packet;

import xyz.orbitary.bits.mc.sendable.Receiver;

import java.util.Collection;
import java.util.List;


/**
 * A receiver that sends Mojang-mapped packets, shared by the Paper and Fabric managers.
 *
 * @since 0.2.3
 */
public interface MojangReceiver extends Receiver {

    net.minecraft.network.chat.Component asVanilla(Component component);

    void sendPackets(final Packet<?> packets);

    default void sendPackets(final Packet<?>... packets) {
        sendPackets(List.of(packets));
    }

    void sendPackets(final Collection<? extends Packet<?>> packets);

}
