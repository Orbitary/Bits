/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper;

import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import xyz.orbitary.bits.BitsPaper;

public class BitsPaperPlugin extends JavaPlugin {
    private @Nullable BitsPaper bits;

    @Override
    public void onEnable() {
        bits = BitsPaper.generic(this);
        bits.startup();
        bits.initialise();
    }

    @Override
    public void onDisable() {
        if (bits != null) {
            bits.cleanup();
            bits.shutdown();
            bits = null;
        }
    }
}
