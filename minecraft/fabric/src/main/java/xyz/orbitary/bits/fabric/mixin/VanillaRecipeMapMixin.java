/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import xyz.orbitary.bits.fabric.module.item.FabricItemRecipes;

import java.util.Map;

@Mixin(RecipeMap.class)
public abstract class VanillaRecipeMapMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, index = 1)
    private static Multimap<RecipeType<?>, RecipeHolder<?>> bits$addByType(Multimap<RecipeType<?>, RecipeHolder<?>> byType) {
        return FabricItemRecipes.withAddedByType(byType);
    }

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, index = 2)
    private static Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> bits$addByKey(Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey) {
        return FabricItemRecipes.withAddedByKey(byKey);
    }
}
