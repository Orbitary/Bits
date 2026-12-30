/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.orbitary.bits.fabric.module.item.FabricItemEvents;

import java.util.Map;

@Mixin(LivingEntity.class)
public abstract class ItemEquipmentMixin {

    @SuppressWarnings("NullAway.Init")
    @Shadow
    @Final
    private Map<EquipmentSlot, ItemStack> lastEquipmentItems;

    @Inject(method = "handleEquipmentChanges(Ljava/util/Map;)V", at = @At("HEAD"))
    private void bits$equipment(Map<EquipmentSlot, ItemStack> changedItems, CallbackInfo info) {
        FabricItemEvents.equipment((LivingEntity) (Object) this, changedItems, lastEquipmentItems);
    }

}
