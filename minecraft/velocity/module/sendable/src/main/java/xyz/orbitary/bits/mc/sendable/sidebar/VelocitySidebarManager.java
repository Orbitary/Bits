/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.sidebar;

import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.collection.WeakStorage;
import xyz.orbitary.bits.mc.sendable.impl.sidebar.AbstractSidebar;
import xyz.orbitary.bits.mc.sendable.impl.sidebar.SidebarManager;


public class VelocitySidebarManager extends SidebarManager {

    @Override
    protected void render(Receiver receiver, WeakStorage<? extends AbstractSidebar> storage) {
        // shortcut: Velocity has no scoreboard API.
    }

}
