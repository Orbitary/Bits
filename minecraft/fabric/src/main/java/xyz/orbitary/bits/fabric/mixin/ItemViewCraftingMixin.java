/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import xyz.orbitary.bits.mc.module.item.ItemViews;

@Mixin(CraftingMenu.class)
public abstract class ItemViewCraftingMixin {
    @ModifyArg(
      method = "slotChangedCraftingGrid",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ClientboundContainerSetSlotPacket;<init>(IIILnet/minecraft/world/item/ItemStack;)V")
    )
    private static ItemStack bits$renderResult(ItemStack result, @Local(argsOnly = true) Player player) {
        return ItemViews.render(result, (ServerPlayer) player);
    }
}
