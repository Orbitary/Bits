/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable;

import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.audience.Audience;

import java.util.UUID;


/**
 * A wrapper around a Velocity player, allowing us to abstract the platform.
 */
public interface VelocityReceiver extends Receiver {

    static VelocityReceiver from(final Player player) {
        return new VelocityReceiver() {
            @Override
            public Player getPlayer() {
                return player;
            }


            @Override
            public int hashCode() {
                return getUniqueId().hashCode();
            }

            @Override
            public boolean equals(Object obj) {
                return obj instanceof VelocityReceiver other && getUniqueId().equals(other.getUniqueId());
            }
        };
    }

    @Override
    default UUID getUniqueId() {
        return getPlayer().getUniqueId();
    }

    Player getPlayer();

    default Audience getAudience() {
        return getPlayer();
    }

}
