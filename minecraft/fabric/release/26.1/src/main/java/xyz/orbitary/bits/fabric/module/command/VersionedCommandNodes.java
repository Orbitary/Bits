/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.command;

import net.minecraft.commands.CommandSourceStack;

import xyz.orbitary.bits.mc.module.command.CommandNodeAdapter;


/**
 * Converts command nodes for Minecraft 26.1.
 *
 * @since 0.2.3
 */
final class VersionedCommandNodes {

    private VersionedCommandNodes() {}

    static CommandNodeAdapter<CommandSourceStack> adapter() {
        return CommandNodeAdapter.identity();
    }

}
