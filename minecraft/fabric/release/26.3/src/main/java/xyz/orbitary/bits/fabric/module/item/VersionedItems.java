/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;

import java.util.Set;


/**
 * Differences of Minecraft 26.3 for custom items.
 *
 * @since 0.4.0
 */
final class VersionedItems {

    private VersionedItems() {}

    /** The recipes without those of Bits, which {@link RecipeMap} adds again by itself. */
    static RecipeMap loadedRecipes(MinecraftServer server, RecipeMap current, Set<RecipeHolder<?>> own) {
        return RecipeMap.create(server.reloadableRegistries().lookup().lookupOrThrow(Registries.RECIPE));
    }

    static void swing(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        player.swingAndResetAttackStrength(hand, stack.getInteractAnimation(), true);
    }

}
