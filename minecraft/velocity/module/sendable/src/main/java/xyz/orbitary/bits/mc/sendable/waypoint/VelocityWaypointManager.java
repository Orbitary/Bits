/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.waypoint;

import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.collection.WeakStorage;
import xyz.orbitary.bits.mc.sendable.impl.waypoint.AbstractWaypoint;
import xyz.orbitary.bits.mc.sendable.impl.waypoint.WaypointManager;


public class VelocityWaypointManager extends WaypointManager {

    @Override
    protected void render(Receiver receiver, WeakStorage<? extends AbstractWaypoint> storage) {
        // shortcut: Velocity has no locator-bar API.
    }

}
