/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.orbitary.bits.fabric.module.item.FabricItems;
import xyz.orbitary.bits.mc.module.gui.GuiMenu;

@Mixin(ServerPlayer.class)
public abstract class ItemMenuUpdateMixin {

    @Inject(method = "initMenu", at = @At("HEAD"))
    private void bits$update(AbstractContainerMenu menu, CallbackInfo info) {
        if (menu instanceof GuiMenu<?>) return;
        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            ItemStack updated = FabricItems.update(stack);
            if (updated != stack) slot.set(updated);
        }
    }

}
