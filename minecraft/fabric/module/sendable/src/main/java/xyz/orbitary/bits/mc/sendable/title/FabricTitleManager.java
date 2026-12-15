/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.title;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;

import xyz.orbitary.bits.format.Time;
import xyz.orbitary.bits.mc.sendable.FabricComponents;
import xyz.orbitary.bits.mc.sendable.FabricReceiver;
import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.impl.title.TitleManager;


public class FabricTitleManager extends TitleManager {

    @Override
    protected void sendTitle(Receiver receiver, Component title, Component subtitle, Title.Times times) {
        if (!(receiver instanceof FabricReceiver fabricReceiver)) return;

        fabricReceiver.sendPackets(new ClientboundSetTitlesAnimationPacket(
          Time.TO_TICKS(times.fadeIn()),
          Time.TO_TICKS(times.stay()),
          Time.TO_TICKS(times.fadeOut())
        ));

        fabricReceiver.sendPackets(new ClientboundSetSubtitleTextPacket(
          FabricComponents.asVanilla(subtitle)
        ));

        fabricReceiver.sendPackets(new ClientboundSetTitleTextPacket(
          FabricComponents.asVanilla(title)
        ));
    }

    @Override
    protected void clearTitle(Receiver receiver) {
        if (!(receiver instanceof FabricReceiver fabricReceiver)) return;

        fabricReceiver.sendPackets(new ClientboundSetTitlesAnimationPacket(0, 0, 0));
        fabricReceiver.sendPackets(new ClientboundSetSubtitleTextPacket(net.minecraft.network.chat.Component.empty()));
        fabricReceiver.sendPackets(new ClientboundSetTitleTextPacket(net.minecraft.network.chat.Component.empty()));
    }

}
