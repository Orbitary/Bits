/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.orbitary.bits.fabric.module.item.FabricItemEvents;

@Mixin(LivingEntity.class)
public abstract class ItemConsumeMixin {

    @Inject(method = "completeUsingItem()V", at = @At("HEAD"), cancellable = true)
    private void bits$consume(CallbackInfo info) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (FabricItemEvents.consume(entity, entity.getUseItem(), entity.getUsedItemHand())) info.cancel();
    }

}
