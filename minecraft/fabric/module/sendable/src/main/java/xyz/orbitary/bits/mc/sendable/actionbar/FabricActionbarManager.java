/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.actionbar;

import net.kyori.adventure.text.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;

import xyz.orbitary.bits.mc.sendable.FabricComponents;
import xyz.orbitary.bits.mc.sendable.FabricReceiver;
import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.impl.actionbar.ActionbarManager;


public class FabricActionbarManager extends ActionbarManager {

    @Override
    protected void sendActionbar(Receiver receiver, Component content) {
        if (!(receiver instanceof FabricReceiver fabricReceiver)) return;

        fabricReceiver.sendPackets(new ClientboundSetActionBarTextPacket(
          FabricComponents.asVanilla(content)
        ));
    }

}
