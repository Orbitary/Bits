/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.mc.sendable.actionbar.FabricActionbarManager;
import xyz.orbitary.bits.mc.sendable.bossbar.FabricBossbarManager;
import xyz.orbitary.bits.mc.sendable.impl.actionbar.ActionbarManager;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.BossbarManager;
import xyz.orbitary.bits.mc.sendable.impl.sidebar.SidebarManager;
import xyz.orbitary.bits.mc.sendable.impl.tablist.TablistManager;
import xyz.orbitary.bits.mc.sendable.impl.title.TitleManager;
import xyz.orbitary.bits.mc.sendable.impl.waypoint.WaypointManager;
import xyz.orbitary.bits.mc.sendable.sidebar.FabricSidebarManager;
import xyz.orbitary.bits.mc.sendable.tablist.FabricTablistManager;
import xyz.orbitary.bits.mc.sendable.title.FabricTitleManager;
import xyz.orbitary.bits.mc.sendable.waypoint.FabricWaypointManager;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


/**
 * Ticks sendables asynchronously every 50 ms. Sendable callbacks must not access live server state
 * directly; schedule server operations on the server thread.
 */
public class FabricSendableOrchestrator extends SendableOrchestrator {
    private @Nullable ScheduledExecutorService ticker;
    private @Nullable MinecraftServer server;

    @Override
    public void startup() {
        super.startup();
        // Runs async: Sendable.onTick/onExpire/onAdd callbacks execute off the main thread.
        ticker = Executors.newSingleThreadScheduledExecutor(
          Thread.ofVirtual().name("Bits-Fabric-Sendable-Ticker").factory()
        );
        ticker.scheduleAtFixedRate(
          () -> {
              try {
                  tickAll();
              } catch (Exception e) {
                  Logger.exception("Fabric sendable tick failed", e);
              }
          },
          0,
          50,
          TimeUnit.MILLISECONDS
        );

        ServerLifecycleEvents.SERVER_STARTING.register(server -> this.server = server);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> this.server = null);

        ServerPlayConnectionEvents.JOIN.register((handler, _, _) -> onPlayerJoin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, _) -> onPlayerQuit(handler.getPlayer()));
    }

    @Override
    public void shutdown() {
        if (ticker != null) {
            ticker.shutdownNow();
            ticker = null;
        }
        server = null;
    }

    @Override
    public Collection<? extends Receiver> getAllReceivers() {
        if (server == null) return List.of();
        return server.getPlayerList().getPlayers().stream().map(FabricReceiver::from).toList();
    }

    @Override
    protected ActionbarManager createActionbarManager() {
        return new FabricActionbarManager();
    }

    @Override
    protected BossbarManager createBossbarManager() {
        return new FabricBossbarManager();
    }

    @Override
    protected SidebarManager createSidebarManager() {
        return new FabricSidebarManager();
    }

    @Override
    protected TablistManager createTablistManager() {
        return new FabricTablistManager();
    }

    @Override
    protected TitleManager createTitleManager() {
        return new FabricTitleManager();
    }

    @Override
    protected WaypointManager createWaypointManager() {
        return new FabricWaypointManager();
    }


    public void onPlayerJoin(ServerPlayer player) {
        getAllManagers().forEach(manager -> manager.startupReceiver(createReceiver(player)));
    }

    public final void onPlayerQuit(ServerPlayer player) {
        getAllManagers().forEach(manager -> manager.shutdownReceiver(createReceiver(player)));
    }


    protected FabricReceiver createReceiver(ServerPlayer player) {
        return FabricReceiver.from(player);
    }

}
