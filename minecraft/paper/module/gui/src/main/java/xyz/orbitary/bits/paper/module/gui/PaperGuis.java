/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.gui;

import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftHumanEntity;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import xyz.orbitary.bits.BitsPaper;
import xyz.orbitary.bits.lifecycle.manager.BitsModule;
import xyz.orbitary.bits.mc.module.gui.GuiSessions;
import xyz.orbitary.bits.module.gui.Gui;
import xyz.orbitary.bits.module.gui.GuiViewer;
import xyz.orbitary.bits.module.gui.Window;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Shows server-side chest and hopper GUIs on Paper and Folia. Every change to a player's screen runs on that player's
 * thread through the player's entity scheduler, so no global scheduler is used.
 *
 * @since 0.4.0
 */
public final class PaperGuis implements BitsModule, Listener {

    private final GuiSessions<ItemStack> sessions;

    public PaperGuis() {
        this((item, _) -> item);
    }

    /**
     * @param transform applied to every item just before a viewer sees it, for example to translate it.
     *                  It must not mutate its input.
     *
     * @since 0.3.0
     */
    public PaperGuis(BiFunction<ItemStack, GuiViewer, ItemStack> transform) {
        this.sessions = GuiSessions.of(new PaperGuiPlatform(transform));
    }

    @Override
    public void startup() {
        Bukkit.getPluginManager().registerEvents(this, BitsPaper.get().plugin());
    }

    @Override
    public void shutdown() {
        HandlerList.unregisterAll(this);
    }

    /**
     * Opens the GUI for the player and pushes it on the player's windows.
     *
     * @param player the player
     * @param gui    the GUI
     *
     * @return the window that was shown, or an exceptional future when the player left or the GUI cannot open
     *
     * @since 0.4.0
     */
    public CompletableFuture<Window<ItemStack>> open(Player player, Gui<ItemStack> gui) {
        return onPlayer(player, handle -> sessions.open(handle, gui));
    }

    /**
     * Closes the top window of the player and shows the one below it, or closes the screen when none is below.
     *
     * @param player the player
     *
     * @return a future that completes once the window changed
     *
     * @since 0.4.0
     */
    public CompletableFuture<Void> back(Player player) {
        return onPlayer(player, handle -> {
            sessions.back(handle);
            return null;
        });
    }

    /**
     * Closes every window of the player and the player's screen when it shows one of these GUIs.
     *
     * @param player the player
     *
     * @return a future that completes once the windows are closed
     *
     * @since 0.4.0
     */
    public CompletableFuture<Void> closeAll(Player player) {
        return onPlayer(player, handle -> {
            sessions.closeAll(handle);
            return null;
        });
    }

    /**
     * Marks the top window of every player dirty, so each re-renders on its next tick. Safe from any thread.
     *
     * @since 0.4.0
     */
    public void updateAll() {
        sessions.updateAll();
    }

    public void updateAll(Predicate<? super Window<ItemStack>> filter) {
        sessions.updateAll(filter);
    }

    public Optional<Window<ItemStack>> window(Player player) {
        return sessions.window(player.getUniqueId());
    }

    public List<Window<ItemStack>> windows(Predicate<? super Window<ItemStack>> filter) {
        return sessions.windows(filter);
    }

    /**
     * Lets every click on a menu of this module reach the menu, which never moves an item. Without this, a
     * cancelled event (Paper cancels spectator clicks, and item protection listeners cancel clicks on locked
     * items) would leave the GUI dead.
     *
     * @param event the click
     *
     * @since 0.4.0
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof CraftHumanEntity human)) return;
        net.minecraft.world.entity.player.Player handle = human.getHandle();
        if (handle.containerMenu instanceof PaperGuiMenu) event.setResult(Event.Result.ALLOW);
    }

    private <T> CompletableFuture<T> onPlayer(Player player, Function<ServerPlayer, T> action) {
        CompletableFuture<T> future = new CompletableFuture<>();
        player.getScheduler().run(BitsPaper.get().plugin(), _ -> {
            try {
                future.complete(action.apply(((CraftPlayer) player).getHandle()));
            } catch (RuntimeException exception) {
                future.completeExceptionally(exception);
            }
        }, () -> future.completeExceptionally(new IllegalStateException("The player left before the GUI ran")));
        return future;
    }

}
