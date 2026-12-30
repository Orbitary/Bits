/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.kyori.adventure.key.Key;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import xyz.orbitary.bits.fabric.module.item.FabricItem;
import xyz.orbitary.bits.fabric.module.item.FabricItemDefinition;
import xyz.orbitary.bits.fabric.module.item.FabricItemRecipes;
import xyz.orbitary.bits.fabric.module.item.FabricItems;
import xyz.orbitary.bits.module.item.LoreLayout;

import java.util.List;
import java.util.Map;

public final class ItemRecipeGameTest {
    private static final Key PLAIN = Key.key("bits_test:plain");
    private static final Key ALLOWED = Key.key("bits_test:allowed");

    @GameTest
    public void customIngredientMatchesRenamedItemOnly(GameTestHelper helper) {
        Plain plain = new Plain();
        FabricItems items = start(helper, plain, new Allowed());
        Ingredient ingredient = new FabricItemRecipes(items).custom(PLAIN);
        ItemStack stack = items.stack(plain);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Renamed"));
        helper.assertTrue(ingredient.test(stack), "renamed custom item fits the custom ingredient");
        helper.assertTrue(!ingredient.test(new ItemStack(Items.APPLE)), "vanilla apple does not fit the custom ingredient");
        helper.succeed();
    }

    @GameTest
    public void shapedRecipeMatchesCustomIngredient(GameTestHelper helper) {
        Plain plain = new Plain();
        FabricItems items = start(helper, plain, new Allowed());
        FabricItemRecipes recipes = new FabricItemRecipes(items);
        ShapedRecipe recipe = recipes.shaped(ALLOWED, 1, List.of("a"), Map.of('a', recipes.custom(PLAIN)));
        helper.assertTrue(recipe.matches(CraftingInput.of(1, 1, List.of(items.stack(plain))), helper.getLevel()), "custom item fits the shaped recipe");
        helper.assertTrue(!recipe.matches(CraftingInput.of(1, 1, List.of(new ItemStack(Items.APPLE))), helper.getLevel()), "vanilla apple does not fit the shaped recipe");
        helper.succeed();
    }

    @GameTest
    public void vanillaRecipesRejectCustomItemUnlessAllowed(GameTestHelper helper) {
        Plain plain = new Plain();
        Allowed allowed = new Allowed();
        FabricItems items = start(helper, plain, allowed);
        FabricItemRecipes recipes = new FabricItemRecipes(items);
        ItemStack plainStack = items.stack(plain);
        ItemStack allowedStack = items.stack(allowed);
        Ingredient apple = Ingredient.of(Items.APPLE);
        helper.assertTrue(!apple.test(plainStack), "vanilla ingredient rejects a custom item");
        helper.assertTrue(apple.test(allowedStack), "vanilla ingredient accepts an item that allows vanilla recipes");
        ShapelessRecipe recipe = recipes.shapeless(ALLOWED, 1, List.of(apple, Ingredient.of(Items.STICK)));
        helper.assertTrue(!recipe.matches(CraftingInput.of(2, 1, List.of(plainStack, new ItemStack(Items.STICK))), helper.getLevel()), "shapeless vanilla recipe rejects a custom item");
        helper.assertTrue(recipe.matches(CraftingInput.of(2, 1, List.of(allowedStack, new ItemStack(Items.STICK))), helper.getLevel()), "shapeless vanilla recipe accepts an allowed item");
        helper.succeed();
    }

    private static FabricItems start(GameTestHelper helper, FabricItem plain, FabricItem allowed) {
        FabricItems items = new FabricItems("bits_test", new LoreLayout());
        items.registry().register(PLAIN, plain);
        items.registry().register(ALLOWED, allowed);
        items.start(helper.getLevel().getServer());
        return items;
    }

    private static final class Plain extends FabricItem {

        @Override
        protected void define(FabricItemDefinition item) {
            item.base(Items.APPLE);
        }

    }

    private static final class Allowed extends FabricItem {

        @Override
        protected void define(FabricItemDefinition item) {
            item.base(Items.APPLE).allowVanillaRecipes();
        }

    }

}
