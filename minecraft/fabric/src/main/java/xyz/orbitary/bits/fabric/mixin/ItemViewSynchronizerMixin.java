/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerSynchronizer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import xyz.orbitary.bits.mc.module.item.ItemViews;

@Mixin(ServerPlayer.class)
public abstract class ItemViewSynchronizerMixin {
    @ModifyArg(
      method = "initMenu",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;setSynchronizer(Lnet/minecraft/world/inventory/ContainerSynchronizer;)V")
    )
    private ContainerSynchronizer bits$renderItems(ContainerSynchronizer vanilla) {
        return ItemViews.wrap(vanilla, (ServerPlayer) (Object) this);
    }
}
