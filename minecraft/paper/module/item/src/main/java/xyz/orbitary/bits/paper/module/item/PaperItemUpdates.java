/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import xyz.orbitary.bits.mc.module.item.ItemEngine;

final class PaperItemUpdates implements Listener {

    private final ItemEngine<PaperItemDefinition> engine;

    PaperItemUpdates(ItemEngine<PaperItemDefinition> engine) {
        this.engine = engine;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        updateAll(player.getInventory());
        updateAll(player.getEnderChest());
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Item item = event.getItem();
        ItemStack stored = CraftItemStack.unwrap(item.getItemStack());
        ItemStack updated = engine.update(stored);
        if (updated != stored) item.setItemStack(CraftItemStack.asBukkitCopy(updated));
    }

    @EventHandler
    public void onOpen(InventoryOpenEvent event) {
        updateAll(event.getView().getTopInventory());
    }

    private void updateAll(Inventory inventory) {
        org.bukkit.inventory.ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (contents[slot] == null) continue;
            ItemStack stored = CraftItemStack.unwrap(contents[slot]);
            ItemStack updated = engine.update(stored);
            if (updated != stored) inventory.setItem(slot, CraftItemStack.asBukkitCopy(updated));
        }
    }
}
