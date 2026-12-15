/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable;

import net.kyori.adventure.platform.modcommon.MinecraftAudiences;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.ComponentSerializer;
import net.minecraft.core.RegistryAccess;
import org.jetbrains.annotations.Nullable;


/**
 * Converts Adventure components to vanilla components for packet construction.
 * The Fabric equivalent of Paper's {@code PaperAdventure.asVanillaNullToEmpty}.
 */
public final class FabricComponents {
    private static final ComponentSerializer<Component, Component, net.minecraft.network.chat.Component> SERIALIZER =
      MinecraftAudiences.nonWrappingSerializer(() -> RegistryAccess.EMPTY);

    private FabricComponents() {}

    public static net.minecraft.network.chat.Component asVanilla(@Nullable Component component) {
        if (component == null) return net.minecraft.network.chat.Component.empty();
        return SERIALIZER.serialize(component);
    }

}
