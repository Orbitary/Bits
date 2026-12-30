/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.orbitary.bits.fabric.module.item.FabricItemEvents;

@Mixin(LivingEntity.class)
public abstract class ItemTotemMixin {

    @Inject(method = "checkTotemDeathProtection(Lnet/minecraft/world/damagesource/DamageSource;)Z", at = @At("HEAD"), cancellable = true)
    private void bits$totem(DamageSource source, CallbackInfoReturnable<Boolean> info) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (FabricItemEvents.totem((LivingEntity) (Object) this)) info.setReturnValue(false);
    }

}
