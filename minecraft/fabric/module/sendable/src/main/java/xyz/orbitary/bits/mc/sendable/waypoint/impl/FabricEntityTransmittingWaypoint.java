/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.waypoint.impl;

import net.minecraft.world.entity.LivingEntity;

import xyz.orbitary.bits.mc.sendable.impl.waypoint.AbstractTransmittingWaypoint;

import java.util.UUID;


public abstract class FabricEntityTransmittingWaypoint extends AbstractTransmittingWaypoint {
    private final LivingEntity livingEntity;

    protected FabricEntityTransmittingWaypoint(LivingEntity livingEntity) {
        this.livingEntity = livingEntity;
    }

    @Override
    public UUID getTransmitterUUID() {
        return livingEntity.getUUID();
    }

}
