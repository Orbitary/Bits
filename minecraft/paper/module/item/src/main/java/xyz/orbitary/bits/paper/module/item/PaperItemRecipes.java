/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.BitsPaper;
import xyz.orbitary.bits.lifecycle.manager.BitsModule;
import xyz.orbitary.bits.module.item.CustomItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Crafting recipes with custom items as ingredients and results. An ingredient matches by item ID, so a renamed or
 * updated item still fits, while a plain item of the same material does not. A custom item in any other recipe is
 * refused unless its definition calls {@code allowVanillaRecipes}. Call {@link #startup} after {@link PaperItems#startup}.
 *
 * @since 0.4.0
 */
public final class PaperItemRecipes implements BitsModule, Listener {

    private final PaperItems items;
    private final Map<NamespacedKey, Map<Key, Integer>> required = new HashMap<>();

    /**
     * @param items the custom items that the recipes use, already started
     *
     * @since 0.4.0
     */
    public PaperItemRecipes(PaperItems items) {
        this.items = items;
    }

    /**
     * Finds the items that allow vanilla recipes and starts checking crafts. Call it once the items are started.
     *
     * @since 0.4.0
     */
    @Override
    public void startup() {
        Bukkit.getPluginManager().registerEvents(this, BitsPaper.get().plugin());
    }

    /**
     * Stops checking crafts. The recipes that were added stay registered.
     *
     * @since 0.4.0
     */
    @Override
    public void shutdown() {
        HandlerList.unregisterAll(this);
    }

    /**
     * @param material the vanilla material of the ingredient
     *
     * @return an ingredient that accepts any stack of the material
     *
     * @since 0.4.0
     */
    public Ingredient material(Material material) {
        return new Ingredient(material, null);
    }

    /**
     * @param item the custom item of the ingredient
     *
     * @return an ingredient that accepts any stack of the item, by its ID, whatever its name or lore
     *
     * @since 0.4.0
     */
    public Ingredient custom(CustomItem<PaperItemDefinition> item) {
        return new Ingredient(items.stack(item).getType(), item);
    }

    /**
     * Registers a shaped recipe.
     *
     * @param key         the key of the recipe, which must not be registered already
     * @param result      the custom item that the recipe makes
     * @param amount      the number of results
     * @param shape       the rows of the recipe, where a space is an empty slot
     * @param ingredients the ingredient of each symbol in the shape
     *
     * @return the key of the recipe
     *
     * @throws IllegalStateException when a recipe with the key is already registered
     *
     * @since 0.4.0
     */
    public NamespacedKey shaped(NamespacedKey key, CustomItem<PaperItemDefinition> result, int amount, List<String> shape, Map<Character, Ingredient> ingredients) {
        ShapedRecipe recipe = new ShapedRecipe(key, stack(result, amount));
        recipe.shape(shape.toArray(String[]::new));
        ingredients.forEach((symbol, ingredient) -> recipe.setIngredient(symbol, choice(ingredient)));
        Map<Key, Integer> customs = new HashMap<>();
        for (char symbol : String.join("", shape).toCharArray()) {
            Ingredient ingredient = ingredients.get(symbol);
            if (ingredient != null && ingredient.item() != null) customs.merge(ingredient.item().id(), 1, Integer::sum);
        }
        return register(key, recipe, customs);
    }

    /**
     * Registers a shapeless recipe.
     *
     * @param key         the key of the recipe, which must not be registered already
     * @param result      the custom item that the recipe makes
     * @param amount      the number of results
     * @param ingredients the ingredients, each taking one slot
     *
     * @return the key of the recipe
     *
     * @throws IllegalStateException when a recipe with the key is already registered
     *
     * @since 0.4.0
     */
    public NamespacedKey shapeless(NamespacedKey key, CustomItem<PaperItemDefinition> result, int amount, List<Ingredient> ingredients) {
        ShapelessRecipe recipe = new ShapelessRecipe(key, stack(result, amount));
        Map<Key, Integer> customs = new HashMap<>();
        for (Ingredient ingredient : ingredients) {
            recipe.addIngredient(choice(ingredient));
            if (ingredient.item() != null) customs.merge(ingredient.item().id(), 1, Integer::sum);
        }
        return register(key, recipe, customs);
    }

    /**
     * Checks a craft against a recipe, so that an ingredient of the wrong ID or a custom item in a vanilla recipe is
     * refused. Vanilla recipes are the ones that were not registered here.
     *
     * @param recipe the key of the recipe that the crafting grid matches
     * @param matrix the crafting grid, where a null or empty slot is ignored
     *
     * @return whether the custom items of the grid fit the recipe
     *
     * @since 0.4.0
     */
    public boolean accepts(NamespacedKey recipe, ItemStack[] matrix) {
        Map<Key, Integer> left = new HashMap<>(required.getOrDefault(recipe, Map.of()));
        for (ItemStack stack : matrix) {
            if (stack == null || stack.isEmpty()) continue;
            Optional<CustomItem<PaperItemDefinition>> item = items.item(stack);
            if (item.isEmpty()) continue;
            Key id = item.get().id();
            int needed = left.getOrDefault(id, 0);
            if (needed > 0) {
                if (needed == 1) left.remove(id);
                else left.put(id, needed - 1);
            } else if (!items.engine().definition(item.get()).isVanillaRecipesAllowed()) {
                return false;
            }
        }
        return left.isEmpty();
    }

    @EventHandler
    public void onPrepare(PrepareItemCraftEvent event) {
        Recipe recipe = event.getRecipe();
        if (recipe instanceof Keyed keyed && !accepts(keyed.getKey(), event.getInventory().getMatrix())) {
            event.getInventory().setResult(null);
        }
    }

    private NamespacedKey register(NamespacedKey key, Recipe recipe, Map<Key, Integer> customs) {
        if (!Bukkit.addRecipe(recipe)) throw new IllegalStateException("A recipe with the key " + key + " is already registered");
        required.put(key, Map.copyOf(customs));
        return key;
    }

    private ItemStack stack(CustomItem<PaperItemDefinition> item, int amount) {
        ItemStack stack = items.stack(item);
        stack.setAmount(amount);
        return stack;
    }

    private static RecipeChoice choice(Ingredient ingredient) {
        return RecipeChoice.itemType(ingredient.material().asItemType());
    }

    /**
     * One ingredient of a recipe. Its material is the base material of the custom item, or the vanilla material.
     *
     * @param material the material that the ingredient accepts
     * @param item     the custom item that the ingredient accepts by ID, or null for a vanilla material
     *
     * @since 0.4.0
     */
    public record Ingredient(Material material, @Nullable CustomItem<PaperItemDefinition> item) {}
}
