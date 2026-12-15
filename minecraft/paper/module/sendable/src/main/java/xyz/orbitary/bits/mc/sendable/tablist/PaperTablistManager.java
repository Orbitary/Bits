/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.tablist;

import io.papermc.paper.adventure.PaperAdventure;
import net.kyori.adventure.text.Component;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;

import xyz.orbitary.bits.mc.sendable.PaperReceiver;
import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.impl.tablist.TablistManager;


public class PaperTablistManager extends TablistManager {

    @Override
    protected void sendTablist(Receiver receiver, Component header, Component footer) {
        if (!(receiver instanceof PaperReceiver paperReceiver)) return;

        paperReceiver.sendPackets(new ClientboundTabListPacket(
          PaperAdventure.asVanillaNullToEmpty(header),
          PaperAdventure.asVanillaNullToEmpty(footer)
        ));
    }

}
