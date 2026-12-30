/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.orbitary.bits.mc.module.item.ItemViews;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ItemViewCreativeMixin {
    @SuppressWarnings("NullAway.Init")
    @Shadow public ServerPlayer player;

    @Inject(
      method = "handleSetCreativeModeSlot",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundSetCreativeModeSlotPacket;itemStack()Lnet/minecraft/world/item/ItemStack;")
    )
    private void bits$strip(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo info, @Share("stale") LocalBooleanRef stale) {
        stale.set(ItemViews.strip(packet.itemStack(), player));
    }

    @Inject(method = "handleSetCreativeModeSlot", at = @At("RETURN"))
    private void bits$resend(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo info, @Share("stale") LocalBooleanRef stale) {
        if (stale.get()) player.inventoryMenu.sendAllDataToRemote();
    }
}
