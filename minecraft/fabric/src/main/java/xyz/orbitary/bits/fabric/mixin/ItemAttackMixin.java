/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import xyz.orbitary.bits.fabric.module.item.FabricItemEvents;

import java.util.OptionalDouble;

@Mixin(Player.class)
public abstract class ItemAttackMixin {

    @WrapOperation(method = "attack(Lnet/minecraft/world/entity/Entity;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z", ordinal = 0))
    private boolean bits$attack(Entity target, DamageSource source, float damage, Operation<Boolean> original) {
        if (!((Object) this instanceof ServerPlayer player)) return original.call(target, source, damage);
        OptionalDouble adjusted = FabricItemEvents.attack(player, damage);
        return adjusted.isPresent() && original.call(target, source, (float) adjusted.getAsDouble());
    }

}
