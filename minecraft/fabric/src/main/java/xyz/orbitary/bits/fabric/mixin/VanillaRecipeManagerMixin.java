/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.mixin;

import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.orbitary.bits.fabric.module.item.FabricItemRecipes;

@Mixin(RecipeManager.class)
public abstract class VanillaRecipeManagerMixin {
    @SuppressWarnings("NullAway.Init")
    @Mutable
    @Shadow
    private RecipeMap recipes;

    @Inject(method = "finalizeRecipeLoading", at = @At("HEAD"))
    private void bits$rebuildAdded(FeatureFlagSet enabledFlags, CallbackInfo ci) {
        RecipeMap rebuilt = FabricItemRecipes.rebuiltRecipes(this.recipes);
        if (rebuilt != null) this.recipes = rebuilt;
    }
}
