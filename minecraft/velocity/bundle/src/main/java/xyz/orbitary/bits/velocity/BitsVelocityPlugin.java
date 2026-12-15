/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.velocity;

import com.google.inject.Inject;
import com.google.inject.Injector;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.Nullable;

import xyz.orbitary.bits.BitsVelocity;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.util.UpdateChecker;

import java.nio.file.Path;


public class BitsVelocityPlugin {
    private final ProxyServer server;
    private final Injector injector;
    private final Path dataDirectory;
    private @Nullable BitsVelocity bits;

    @Inject
    public BitsVelocityPlugin(ProxyServer server, Injector injector, @DataDirectory Path dataDirectory) {
        this.server = server;
        this.injector = injector;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        bits = BitsVelocity.generic(this, injector);
        bits.startup();
        bits.initialise();

        var configFile = dataDirectory.resolve("config.yml");
        UpdateChecker.writeDefaultConfig(configFile);
        if (UpdateChecker.isEnabled(configFile)) {
            UpdateChecker.startDailyChecks("velocity", currentVersion(), message -> Logger.warn(message));
        }
    }

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        var player = event.getPlayer();
        if (!player.hasPermission("bits.admin")) return;
        if (!UpdateChecker.isUpdateAvailable(currentVersion())) return;

        player.sendMessage(Component.text("Bits update available: " + UpdateChecker.getLatestBaseVersion() + " (you have " + currentVersion() + "). Download: " + UpdateChecker.PROJECT_URL, NamedTextColor.YELLOW));
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        if (bits != null) {
            bits.cleanup();
            bits.shutdown();
            bits = null;
        }
    }

    private String currentVersion() {
        return server.getPluginManager().getPlugin("bits")
          .flatMap(plugin -> plugin.getDescription().getVersion())
          .orElse("");
    }
}
