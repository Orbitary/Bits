/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.tablist;

import net.kyori.adventure.text.Component;

import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.VelocityReceiver;
import xyz.orbitary.bits.mc.sendable.impl.tablist.TablistManager;


public class VelocityTablistManager extends TablistManager {

    @Override
    protected void sendTablist(Receiver receiver, Component header, Component footer) {
        if (!(receiver instanceof VelocityReceiver velocityReceiver)) return;

        velocityReceiver.getAudience().sendPlayerListHeaderAndFooter(header, footer);
    }

}
