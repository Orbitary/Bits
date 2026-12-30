/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item.test;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemInfo;
import xyz.orbitary.bits.paper.module.item.PaperItem;
import xyz.orbitary.bits.paper.module.item.PaperItemDefinition;
import xyz.orbitary.bits.paper.module.item.PaperItemRecipes;
import xyz.orbitary.bits.paper.module.item.PaperItems;

import java.util.List;

public final class RecipeChecks {

    private RecipeChecks() {}

    public static void run(CommandSender sender, PaperItems items) {
        PaperItemRecipes recipes = new PaperItemRecipes(items);
        recipes.startup();
        NamespacedKey key = new NamespacedKey("bitstest", "recipe_checks");
        CustomItem<PaperItemDefinition> plain = items.registry().item(ItemTestPlugin.Plain.class).orElseThrow();
        CustomItem<PaperItemDefinition> allowed = items.registry().item(VanillaAllowed.class).orElseThrow();
        try {
            scenario(sender, "shapelessRecipeRegisters", () -> recipes.shapeless(key, plain, 1, List.of(recipes.custom(plain))));
            scenario(sender, "renamedIngredientAccepted", () -> {
                ItemStack renamed = items.stack(plain);
                ItemMeta meta = renamed.getItemMeta();
                meta.setDisplayName("renamed");
                renamed.setItemMeta(meta);
                check(recipes.accepts(key, new ItemStack[] {renamed}), "a renamed custom ingredient is accepted");
            });
            scenario(sender, "vanillaItemOfSameMaterialRejected", () -> check(!recipes.accepts(key, new ItemStack[] {new ItemStack(Material.PAPER)}), "a vanilla paper is rejected for the custom ingredient"));
            scenario(sender, "customItemInVanillaRecipeRejected", () -> check(!recipes.accepts(NamespacedKey.minecraft("stick"), new ItemStack[] {items.stack(plain)}), "a custom item is rejected by a vanilla recipe"));
            scenario(sender, "allowedCustomItemInVanillaRecipeAccepted", () -> check(recipes.accepts(NamespacedKey.minecraft("stick"), new ItemStack[] {items.stack(allowed)}), "an item that allows vanilla recipes is accepted"));
        } finally {
            Bukkit.removeRecipe(key);
            recipes.shutdown();
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void scenario(CommandSender sender, String name, Runnable check) {
        try {
            check.run();
            sender.sendMessage(name + ": pass");
        } catch (AssertionError | RuntimeException error) {
            sender.sendMessage(name + ": fail, " + error);
        }
    }

    @ItemInfo("vanilla_allowed")
    public static final class VanillaAllowed extends PaperItem {

        @Override
        protected void define(PaperItemDefinition item) {
            item.base(Material.PAPER).allowVanillaRecipes();
        }
    }
}
