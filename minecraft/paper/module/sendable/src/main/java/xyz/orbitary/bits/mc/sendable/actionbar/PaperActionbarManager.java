/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.actionbar;

import io.papermc.paper.adventure.PaperAdventure;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentBuilder;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;

import xyz.orbitary.bits.mc.sendable.PaperReceiver;
import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.impl.actionbar.ActionbarManager;


public class PaperActionbarManager extends ActionbarManager {

    @Override
    protected void sendActionbar(Receiver receiver, Component content) {
        if (!(receiver instanceof PaperReceiver paperReceiver)) return;

        paperReceiver.sendPackets(new ClientboundSetActionBarTextPacket(
          PaperAdventure.asVanillaNullToEmpty(content)
        ));
    }

    /**
     * Merges the given actionbar. A more refined implementation may want to ZEROWIDTH the new content to have more control over spacing and ordering.
     */
    @Override
    protected void merge(ComponentBuilder<?, ?> builder, Component component) {
        builder.append(component);
    }

}
