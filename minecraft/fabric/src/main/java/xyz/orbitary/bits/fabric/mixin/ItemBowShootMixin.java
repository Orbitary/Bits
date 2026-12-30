/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.orbitary.bits.fabric.module.item.FabricItemEvents;

@Mixin(BowItem.class)
public abstract class ItemBowShootMixin {

    @Inject(method = "releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)Z", at = @At("HEAD"), cancellable = true)
    private void bits$shoot(ItemStack stack, Level level, LivingEntity entity, int remainingTime, CallbackInfoReturnable<Boolean> info) {
        if (FabricItemEvents.shoot(entity, stack, entity.getUsedItemHand())) info.setReturnValue(false);
    }

}
