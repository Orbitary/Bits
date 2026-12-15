/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.title;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;

import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.VelocityReceiver;
import xyz.orbitary.bits.mc.sendable.impl.title.TitleManager;


public class VelocityTitleManager extends TitleManager {

    @Override
    protected void sendTitle(Receiver receiver, Component title, Component subtitle, Title.Times times) {
        if (!(receiver instanceof VelocityReceiver velocityReceiver)) return;

        velocityReceiver.getAudience().showTitle(Title.title(title, subtitle, times));
    }

    @Override
    protected void clearTitle(Receiver receiver) {
        if (!(receiver instanceof VelocityReceiver velocityReceiver)) return;

        velocityReceiver.getAudience().clearTitle();
    }

}
