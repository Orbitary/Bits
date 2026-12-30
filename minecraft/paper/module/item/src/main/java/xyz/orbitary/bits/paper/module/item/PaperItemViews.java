/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRecipeBookClickEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;
import xyz.orbitary.bits.mc.module.item.ItemViews;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shows each Paper player the items as {@link ItemViews} renders them. Replaces the container synchroniser of every
 * player, strips the view from creative stacks before they are stored, and resends the screen on the player's
 * thread after the vanilla packets that bypass the synchroniser.
 *
 * @since 0.4.0
 */
public final class PaperItemViews implements Listener {

    private final Plugin plugin;
    private final Field synchronizer;
    private final Map<UUID, Installed> installed = new ConcurrentHashMap<>();

    /**
     * @param plugin the plugin that owns the listener and the scheduled resends
     *
     * @throws IllegalStateException when the container synchroniser of {@link ServerPlayer} cannot be accessed
     *
     * @since 0.4.0
     */
    public PaperItemViews(Plugin plugin) {
        this.plugin = plugin;
        this.synchronizer = synchronizerField();
    }

    /**
     * Restores the vanilla synchroniser of every player that has the view. Call it when the plugin is disabled.
     *
     * @since 0.4.0
     */
    public void shutdown() {
        for (Installed entry : installed.values()) replace(entry.player(), entry.vanilla());
        installed.clear();
    }

    /**
     * Installs the view on the players that are online now, because their joins came before this listener existed.
     *
     * @since 0.4.0
     */
    public void installOnline() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.getScheduler().run(plugin, _ -> install(((CraftPlayer) player).getHandle()), null);
        }
    }

    /**
     * @since 0.4.0
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        install(((CraftPlayer) event.getPlayer()).getHandle());
    }

    /**
     * @since 0.4.0
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        player.getScheduler().run(plugin, _ -> install(((CraftPlayer) player).getHandle()), null);
    }

    /**
     * @since 0.4.0
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        installed.remove(event.getPlayer().getUniqueId());
    }

    /**
     * Strips the view from a creative stack before the server stores it, and corrects the client when it showed
     * something else.
     *
     * @since 0.4.0
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCreative(InventoryCreativeEvent event) {
        if (!(event.getWhoClicked() instanceof CraftPlayer player)) return;
        ServerPlayer handle = player.getHandle();
        ItemStack sent = CraftItemStack.asNMSCopy(event.getCursor());
        ItemStack stripped = sent.copy();
        boolean wrong = ItemViews.strip(stripped, handle);
        if (!ItemStack.matches(sent, stripped)) event.setCursor(CraftItemStack.asBukkitCopy(stripped));
        if (wrong && event.getRawSlot() >= 0) {
            handle.connection.send(new ClientboundContainerSetSlotPacket(
              handle.containerMenu.containerId, handle.containerMenu.getStateId(), event.getRawSlot(), ItemViews.render(stripped, handle)
            ));
        }
    }

    /**
     * Resends the screen after a click, because vanilla updates the crafting result without the synchroniser.
     *
     * @since 0.4.0
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(InventoryClickEvent event) {
        resendNextTick(event.getWhoClicked());
    }

    /**
     * Resends the screen after a close, because vanilla returns the carried item without the synchroniser.
     *
     * @since 0.4.0
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        resendNextTick(event.getPlayer());
    }

    /**
     * Resends the screen after a recipe book click, because vanilla places the recipe without the synchroniser.
     *
     * @since 0.4.0
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRecipeBookClick(PlayerRecipeBookClickEvent event) {
        resendNextTick(event.getPlayer());
    }

    private void resendNextTick(HumanEntity human) {
        if (human instanceof CraftPlayer player) player.getScheduler().run(plugin, _ -> resend(player.getHandle()), null);
    }

    private static void resend(ServerPlayer player) {
        player.inventoryMenu.sendAllDataToRemote();
        if (player.containerMenu != player.inventoryMenu) player.containerMenu.sendAllDataToRemote();
    }

    private void install(ServerPlayer player) {
        ContainerSynchronizer vanilla = current(player);
        ContainerSynchronizer view = ItemViews.wrap(vanilla, player);
        if (view == vanilla) return;
        installed.put(player.getUUID(), new Installed(player, vanilla));
        replace(player, view);
    }

    private void replace(ServerPlayer player, ContainerSynchronizer next) {
        try {
            synchronizer.set(player, next);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot replace the container synchroniser of " + player.getUUID(), exception);
        }
        player.initInventoryMenu();
    }

    private ContainerSynchronizer current(ServerPlayer player) {
        try {
            return (ContainerSynchronizer) synchronizer.get(player);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot read the container synchroniser of " + player.getUUID(), exception);
        }
    }

    private static Field synchronizerField() {
        try {
            Field field = ServerPlayer.class.getDeclaredField("containerSynchronizer");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException exception) {
            throw new IllegalStateException("ServerPlayer has no containerSynchronizer field", exception);
        }
    }

    private record Installed(ServerPlayer player, ContainerSynchronizer vanilla) {}
}
