/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.scheduler.ScheduledTask;
import org.jetbrains.annotations.Nullable;

import xyz.orbitary.bits.BitsVelocity;
import xyz.orbitary.bits.mc.sendable.actionbar.VelocityActionbarManager;
import xyz.orbitary.bits.mc.sendable.bossbar.VelocityBossbarManager;
import xyz.orbitary.bits.mc.sendable.impl.actionbar.ActionbarManager;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.BossbarManager;
import xyz.orbitary.bits.mc.sendable.impl.sidebar.SidebarManager;
import xyz.orbitary.bits.mc.sendable.impl.tablist.TablistManager;
import xyz.orbitary.bits.mc.sendable.impl.title.TitleManager;
import xyz.orbitary.bits.mc.sendable.impl.waypoint.WaypointManager;
import xyz.orbitary.bits.mc.sendable.sidebar.VelocitySidebarManager;
import xyz.orbitary.bits.mc.sendable.tablist.VelocityTablistManager;
import xyz.orbitary.bits.mc.sendable.title.VelocityTitleManager;
import xyz.orbitary.bits.mc.sendable.waypoint.VelocityWaypointManager;
import xyz.orbitary.bits.velocity.util.velocity.listener.PermanentListener;
import xyz.orbitary.bits.velocity.util.velocity.runnable.Tasks;

import java.util.Collection;
import java.util.concurrent.TimeUnit;


public class VelocitySendableOrchestrator extends SendableOrchestrator implements PermanentListener {
    private @Nullable ScheduledTask ticker;

    @Override
    public void startup() {
        super.startup();
        ticker = Tasks.builder(this::tickAll)
          .delay(0, TimeUnit.MILLISECONDS)
          .repeat(50, TimeUnit.MILLISECONDS)
          .schedule();
    }

    @Override
    public void shutdown() {
        ticker = Tasks.cleanup(ticker);
    }

    @Override
    public Collection<? extends Receiver> getAllReceivers() {
        return BitsVelocity.get().getServer().getAllPlayers().stream().map(VelocityReceiver::from).toList();
    }

    @Override
    protected ActionbarManager createActionbarManager() {
        return new VelocityActionbarManager();
    }

    @Override
    protected BossbarManager createBossbarManager() {
        return new VelocityBossbarManager();
    }

    @Override
    protected SidebarManager createSidebarManager() {
        return new VelocitySidebarManager();
    }

    @Override
    protected TablistManager createTablistManager() {
        return new VelocityTablistManager();
    }

    @Override
    protected TitleManager createTitleManager() {
        return new VelocityTitleManager();
    }

    @Override
    protected WaypointManager createWaypointManager() {
        return new VelocityWaypointManager();
    }


    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        getAllManagers().forEach(manager -> manager.startupReceiver(createReceiver(event.getPlayer())));
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        getAllManagers().forEach(manager -> manager.shutdownReceiver(createReceiver(event.getPlayer())));
    }


    protected VelocityReceiver createReceiver(Player player) {
        return VelocityReceiver.from(player);
    }

}
