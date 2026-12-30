/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.orbitary.bits.fabric.module.item.FabricItemEvents;

@Mixin(FishingHook.class)
public abstract class ItemReelInMixin {

    @Inject(method = "retrieve(Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true)
    private void bits$reelIn(ItemStack rod, CallbackInfoReturnable<Integer> info) {
        if (FabricItemEvents.reelIn(((FishingHook) (Object) this).getPlayerOwner(), rod)) info.setReturnValue(0);
    }

}
