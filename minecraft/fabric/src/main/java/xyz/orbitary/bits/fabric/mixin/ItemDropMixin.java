/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.orbitary.bits.fabric.module.item.FabricItemEvents;

@Mixin(ServerPlayer.class)
public abstract class ItemDropMixin {

    @Inject(method = "drop(Z)V", at = @At("HEAD"), cancellable = true)
    private void bits$drop(boolean all, CallbackInfo info) {
        if (FabricItemEvents.drop((ServerPlayer) (Object) this)) info.cancel();
    }

}
