/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.orbitary.bits.fabric.module.item.FabricItemEvents;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ItemSneakMixin {

    @SuppressWarnings("NullAway.Init")
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handlePlayerInput(Lnet/minecraft/network/protocol/game/ServerboundPlayerInputPacket;)V", at = @At("HEAD"), cancellable = true)
    private void bits$sneak(ServerboundPlayerInputPacket packet, CallbackInfo info) {
        boolean sneaking = packet.input().shift();
        if (sneaking != this.player.isShiftKeyDown() && FabricItemEvents.sneak(this.player, sneaking)) info.cancel();
    }

}
