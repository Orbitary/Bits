/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import xyz.orbitary.bits.mc.module.item.ItemViews;

@Mixin(Inventory.class)
public abstract class ItemViewInventoryMixin {
    @SuppressWarnings("NullAway.Init")
    @Shadow @Final public Player player;

    @ModifyReturnValue(method = "createInventoryUpdatePacket", at = @At("RETURN"))
    private ClientboundSetPlayerInventoryPacket bits$renderItem(ClientboundSetPlayerInventoryPacket packet) {
        if (!(player instanceof ServerPlayer viewer)) return packet;
        return new ClientboundSetPlayerInventoryPacket(packet.slot(), ItemViews.render(packet.contents(), viewer));
    }
}
