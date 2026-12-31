/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.kyori.adventure.key.Key;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.module.item.CustomItem;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Recipes that use custom items. A custom ingredient matches by item ID, so a renamed or updated item still fits.
 * Vanilla recipes do not accept a custom item in place of its base item unless the item allows it. {@link #add}
 * puts a recipe into the server's recipe manager, and nothing is registered in a vanilla registry.
 *
 * @since 0.4.0
 */
public final class FabricItemRecipes {
    private static volatile @Nullable FabricItemRecipes installed;

    private final FabricItems items;
    private static final Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> ADDED = new ConcurrentHashMap<>();
    /** Every holder that {@link #add} ever made. By identity, because holders with the same ID are equal. */
    private static final Set<RecipeHolder<?>> OWN = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    /**
     * Creates the recipe builder of one server.
     *
     * @param items the started custom items
     *
     * @since 0.4.0
     */
    public FabricItemRecipes(FabricItems items) {
        this.items = items;
        installed = this;
    }

    /**
     * @param id the ID of a registered item
     *
     * @return an ingredient that accepts any stack of the item, and the base vanilla item to vanilla clients
     *
     * @throws IllegalStateException when the items are not started
     * @throws java.util.NoSuchElementException when no item has the ID
     *
     * @since 0.4.0
     */
    public Ingredient custom(Key id) {
        CustomItem<FabricItemDefinition> item = items.registry().item(id).orElseThrow();
        return new ItemIngredient(items, item, items.stack(item).getItem().builtInRegistryHolder()).toVanilla();
    }

    /**
     * @param result the ID of the item the recipe makes
     * @param amount the number of items the recipe makes
     * @param shape  the rows of the shape, where each character is a key of {@code ingredients} or a space
     * @param ingredients the ingredient of each key character
     *
     * @return a shaped recipe that is checked by {@link Recipe#matches}
     *
     * @throws IllegalStateException when the items are not started
     * @throws java.util.NoSuchElementException when no item has the result ID
     *
     * @since 0.4.0
     */
    public ShapedRecipe shaped(Key result, int amount, List<String> shape, Map<Character, Ingredient> ingredients) {
        return new ShapedRecipe(commonInfo(), bookInfo(), ShapedRecipePattern.of(ingredients, shape), template(result, amount));
    }

    /**
     * @param result      the ID of the item the recipe makes
     * @param amount      the number of items the recipe makes
     * @param ingredients the ingredients, in any order
     *
     * @return a shapeless recipe that is checked by {@link Recipe#matches}
     *
     * @throws IllegalStateException when the items are not started
     * @throws java.util.NoSuchElementException when no item has the result ID
     *
     * @since 0.4.0
     */
    public ShapelessRecipe shapeless(Key result, int amount, List<Ingredient> ingredients) {
        return new ShapelessRecipe(commonInfo(), bookInfo(), template(result, amount), ingredients);
    }

    /**
     * Adds a recipe to the server's recipes, like Paper's {@code Bukkit.addRecipe}. On a running server the players
     * receive the change at once. The recipe is added again on every recipe reload until it is removed.
     *
     * @param id     the ID of the recipe
     * @param recipe the recipe, such as one made by {@link #shaped} or {@link #shapeless}
     *
     * @throws IllegalStateException when a recipe with the ID is already added
     *
     * @since 0.4.0
     */
    public void add(Key id, Recipe<?> recipe) {
        ResourceKey<Recipe<?>> key = recipeKey(id);
        RecipeHolder<?> holder = new RecipeHolder<>(key, recipe);
        if (ADDED.putIfAbsent(key, holder) != null) {
            throw new IllegalStateException("A recipe with the ID " + id + " is already added");
        }
        OWN.add(holder);
        publish();
    }

    /**
     * Removes a recipe that was added by {@link #add}, like Paper's {@code Bukkit.removeRecipe}. On a running server the
     * players receive the change at once.
     *
     * @param id the ID of the recipe
     *
     * @return whether a recipe with the ID was removed
     *
     * @since 0.4.0
     */
    public boolean remove(Key id) {
        boolean removed = ADDED.remove(recipeKey(id)) != null;
        if (removed) publish();
        return removed;
    }

    /**
     * @param byType the recipes of the server by their type
     *
     * @return the recipes with the added recipes included, except those whose ID a server recipe already has
     *
     * @since 0.4.0
     */
    public static Multimap<RecipeType<?>, RecipeHolder<?>> withAddedByType(Multimap<RecipeType<?>, RecipeHolder<?>> byType) {
        if (ADDED.isEmpty()) return byType;
        Set<ResourceKey<Recipe<?>>> serverIds = byType.values().stream().map(RecipeHolder::id).collect(Collectors.toSet());
        ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> builder = ImmutableMultimap.builder();
        builder.putAll(byType);
        ADDED.values().stream().filter(holder -> !serverIds.contains(holder.id()))
          .forEach(holder -> builder.put(holder.value().getType(), holder));
        return builder.build();
    }

    /**
     * @param byKey the recipes of the server by their ID
     *
     * @return the recipes with the added recipes included, except those whose ID a server recipe already has, which are
     *         logged and skipped
     *
     * @since 0.4.0
     */
    public static Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> withAddedByKey(Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey) {
        if (ADDED.isEmpty()) return byKey;
        ImmutableMap.Builder<ResourceKey<Recipe<?>>, RecipeHolder<?>> builder = ImmutableMap.<ResourceKey<Recipe<?>>, RecipeHolder<?>>builder().putAll(byKey);
        ADDED.forEach((key, holder) -> {
            if (byKey.containsKey(key)) {
                Logger.warn("Skipped added recipe {} because a server recipe has the same ID", key.identifier());
            } else {
                builder.put(key, holder);
            }
        });
        return builder.build();
    }

    /**
     * @param current the recipes the server has now
     *
     * @return the server's recipes with the added recipes included, or {@code null} when no server is running
     *
     * @since 0.4.0
     */
    public static @Nullable RecipeMap rebuiltRecipes(RecipeMap current) {
        FabricItemRecipes recipes = installed;
        MinecraftServer server = recipes == null ? null : recipes.items.server();
        return server == null ? null : VersionedItems.loadedRecipes(server, current, OWN);
    }

    /**
     * Tells vanilla recipes whether a stack is a custom item that they must not accept in place of its base item.
     *
     * @param stack the stack to check
     *
     * @return whether the stack is a custom item that does not allow vanilla recipes
     *
     * @since 0.4.0
     */
    public static boolean rejectsVanillaRecipe(ItemStack stack) {
        FabricItemRecipes current = installed;
        return current != null && current.items.item(stack)
          .map(item -> !current.items.engine().definition(item).isVanillaRecipesAllowed())
          .orElse(false);
    }

    private void publish() {
        MinecraftServer server = items.server();
        if (server == null) return;
        RecipeManager recipes = server.getRecipeManager();
        recipes.finalizeRecipeLoading(server.getWorldData().enabledFeatures());
        ClientboundUpdateRecipesPacket packet = new ClientboundUpdateRecipesPacket(
          recipes.getSynchronizedItemProperties(), recipes.getSynchronizedStonecutterRecipes()
        );
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.connection.send(packet);
            player.getRecipeBook().sendInitialRecipeBook(player);
        }
    }

    private ItemStackTemplate template(Key result, int amount) {
        return ItemStackTemplate.fromNonEmptyStack(items.stack(items.registry().item(result).orElseThrow()).copyWithCount(amount));
    }

    private static Recipe.CommonInfo commonInfo() {
        return new Recipe.CommonInfo(true);
    }

    private static CraftingRecipe.CraftingBookInfo bookInfo() {
        return new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, "");
    }

    private static Identifier identifier(Key key) {
        return Identifier.fromNamespaceAndPath(key.namespace(), key.value());
    }

    private static ResourceKey<Recipe<?>> recipeKey(Key id) {
        return ResourceKey.create(Registries.RECIPE, identifier(id));
    }

    private static final CustomIngredientSerializer<ItemIngredient> SERIALIZER = new CustomIngredientSerializer<>() {
        @Override
        public Identifier getIdentifier() {
            return Identifier.fromNamespaceAndPath("bits", "item");
        }

        @Override
        public MapCodec<ItemIngredient> getCodec() {
            return Identifier.CODEC.fieldOf("item").flatXmap(
              id -> DataResult.<ItemIngredient>error(() -> "Bits item ingredients are built in code, not read from " + id),
              ingredient -> DataResult.success(identifier(ingredient.item().id()))
            );
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ItemIngredient> getStreamCodec() {
            return StreamCodec.of(
              (buf, ingredient) -> buf.writeIdentifier(identifier(ingredient.item().id())),
              buf -> {
                  throw new UnsupportedOperationException("Bits item ingredients are only sent to clients that registered them");
              }
            );
        }
    };

    static {
        CustomIngredientSerializer.register(SERIALIZER);
    }

    private record ItemIngredient(FabricItems owner, CustomItem<FabricItemDefinition> item, Holder<Item> base) implements CustomIngredient {
        @Override
        public boolean test(ItemStack stack) {
            return owner.item(stack).filter(item::equals).isPresent();
        }

        @Override
        public Stream<Holder<Item>> items() {
            return Stream.of(base);
        }

        @Override
        public boolean requiresTesting() {
            return true;
        }

        @Override
        public CustomIngredientSerializer<?> getSerializer() {
            return SERIALIZER;
        }
    }
}
