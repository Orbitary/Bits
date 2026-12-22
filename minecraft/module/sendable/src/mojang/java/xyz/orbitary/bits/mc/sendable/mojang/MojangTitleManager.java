/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.mojang;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;

import xyz.orbitary.bits.format.Time;
import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.impl.title.TitleManager;


public class MojangTitleManager extends TitleManager {

    @Override
    protected void sendTitle(Receiver receiver, Component title, Component subtitle, Title.Times times) {
        if (!(receiver instanceof MojangReceiver mojangReceiver)) return;

        mojangReceiver.sendPackets(new ClientboundSetTitlesAnimationPacket(
          Time.TO_TICKS(times.fadeIn()),
          Time.TO_TICKS(times.stay()),
          Time.TO_TICKS(times.fadeOut())
        ));

        mojangReceiver.sendPackets(new ClientboundSetSubtitleTextPacket(
          mojangReceiver.asVanilla(subtitle)
        ));

        mojangReceiver.sendPackets(new ClientboundSetTitleTextPacket(
          mojangReceiver.asVanilla(title)
        ));
    }

    @Override
    protected void clearTitle(Receiver receiver) {
        if (!(receiver instanceof MojangReceiver mojangReceiver)) return;

        mojangReceiver.sendPackets(new ClientboundSetTitlesAnimationPacket(0, 0, 0));
        mojangReceiver.sendPackets(new ClientboundSetSubtitleTextPacket(net.minecraft.network.chat.Component.empty()));
        mojangReceiver.sendPackets(new ClientboundSetTitleTextPacket(net.minecraft.network.chat.Component.empty()));
    }

}
