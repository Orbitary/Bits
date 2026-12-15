/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import xyz.orbitary.bits.BitsPaper;
import xyz.orbitary.bits.util.UpdateChecker;

public class BitsPaperPlugin extends JavaPlugin implements Listener {
    private @Nullable BitsPaper bits;

    @Override
    public void onEnable() {
        bits = BitsPaper.generic(this);
        bits.startup();
        bits.initialise();
        getServer().getPluginManager().registerEvents(this, this);

        UpdateChecker.startDailyChecks(getDataFolder().toPath().resolve("config.yml"), "paper", getPluginMeta().getVersion());
    }

    @Override
    public void onDisable() {
        if (bits != null) {
            bits.cleanup();
            bits.shutdown();
            bits = null;
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        var player = event.getPlayer();
        if (!player.hasPermission("bits.admin")) return;

        var message = UpdateChecker.getMessage(getPluginMeta().getVersion());
        if (message == null) return;

        player.sendMessage(message);
    }
}
