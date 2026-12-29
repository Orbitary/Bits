/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.orbitary.bits.mc.module.gui.GuiMenu;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class SpectatorGuiClickMixin {

    @Redirect(
      method = "handleContainerClick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSpectator()Z")
    )
    private boolean allowSpectatorGuiClick(ServerPlayer player) {
        return player.isSpectator() && !(player.containerMenu instanceof GuiMenu<?>);
    }

}
