/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.gui;

import io.papermc.paper.adventure.PaperAdventure;
import net.kyori.adventure.text.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.inventory.ItemStack;
import xyz.orbitary.bits.module.gui.GuiViewer;
import xyz.orbitary.bits.module.gui.Window;
import xyz.orbitary.bits.mc.module.gui.GuiMenu;
import xyz.orbitary.bits.mc.module.gui.GuiPlatform;
import xyz.orbitary.bits.mc.module.gui.GuiSessions;

import java.util.OptionalInt;
import java.util.function.BiFunction;

final class PaperGuiPlatform implements GuiPlatform<ItemStack> {

    private final BiFunction<ItemStack, GuiViewer, ItemStack> transform;

    PaperGuiPlatform(BiFunction<ItemStack, GuiViewer, ItemStack> transform) {
        this.transform = transform;
    }

    @Override
    public ItemStack transform(ItemStack item, GuiViewer viewer) {
        return transform.apply(item, viewer);
    }

    @Override
    public net.minecraft.world.item.ItemStack toItemStack(ItemStack item) {
        return CraftItemStack.asNMSCopy(item);
    }

    @Override
    public net.minecraft.network.chat.Component toComponent(Component component) {
        return PaperAdventure.asVanilla(component);
    }

    @Override
    public GuiMenu<ItemStack> menu(int containerId, ServerPlayer player, GuiSessions<ItemStack> sessions, Window<ItemStack> window) {
        return new PaperGuiMenu(containerId, player, sessions, window);
    }

    @Override
    public OptionalInt open(ServerPlayer player, MenuProvider provider) {
        return player.openMenu(provider);
    }

}
