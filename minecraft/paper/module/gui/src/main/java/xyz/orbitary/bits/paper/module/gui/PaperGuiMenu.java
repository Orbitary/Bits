/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.gui;

import net.minecraft.server.level.ServerPlayer;
import org.bukkit.craftbukkit.inventory.CraftInventory;
import org.bukkit.craftbukkit.inventory.CraftInventoryView;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.gui.Window;
import xyz.orbitary.bits.mc.module.gui.GuiMenu;
import xyz.orbitary.bits.mc.module.gui.GuiSessions;

final class PaperGuiMenu extends GuiMenu<ItemStack> {

    private final ServerPlayer owner;
    private @Nullable InventoryView view;

    PaperGuiMenu(int containerId, ServerPlayer player, GuiSessions<ItemStack> sessions, Window<ItemStack> window) {
        super(containerId, player, sessions, window);
        this.owner = player;
    }

    @Override
    public InventoryView getBukkitView() {
        if (view == null) {
            view = new CraftInventoryView<>(owner.getBukkitEntity(), new CraftInventory(menuContainer()), this);
        }
        return view;
    }

}
