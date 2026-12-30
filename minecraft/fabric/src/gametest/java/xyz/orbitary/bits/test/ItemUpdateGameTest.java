/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import xyz.orbitary.bits.mc.module.item.ItemFingerprint;
import xyz.orbitary.bits.mc.module.item.ItemUpdater;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

public final class ItemUpdateGameTest {
    private static final Set<DataComponentType<?>> NO_KEPT = Set.of();

    @GameTest
    public void hashIgnoresComponentOrder(GameTestHelper helper) {
        run(helper, registries -> {
            var first = new ItemStack(Items.APPLE);
            first.set(DataComponents.FOOD, food(4));
            first.set(DataComponents.REPAIR_COST, 3);
            var second = new ItemStack(Items.APPLE);
            second.set(DataComponents.REPAIR_COST, 3);
            second.set(DataComponents.FOOD, food(4));
            check(ItemFingerprint.of(first, registries) == ItemFingerprint.of(second, registries), "component order changed the hash");
        });
    }

    @GameTest
    public void hashChangesWithFoodValue(GameTestHelper helper) {
        run(helper, registries -> {
            var four = new ItemStack(Items.APPLE);
            four.set(DataComponents.FOOD, food(4));
            var five = new ItemStack(Items.APPLE);
            five.set(DataComponents.FOOD, food(5));
            check(ItemFingerprint.of(four, registries) != ItemFingerprint.of(five, registries), "food change kept the hash");
        });
    }

    @GameTest
    public void hashChangesWithBaseItem(GameTestHelper helper) {
        run(helper, registries -> check(
            ItemFingerprint.of(new ItemStack(Items.APPLE), registries) != ItemFingerprint.of(new ItemStack(Items.STICK), registries),
            "base item change kept the hash"
        ));
    }

    @GameTest
    public void hashIgnoresBitsItemRoot(GameTestHelper helper) {
        run(helper, registries -> {
            var plain = new ItemStack(Items.APPLE);
            var tagged = new ItemStack(Items.APPLE);
            var root = new CompoundTag();
            root.putString("id", "biomebattle:apple");
            var custom = new CompoundTag();
            custom.put("bits_item", root);
            CustomData.set(DataComponents.CUSTOM_DATA, tagged, custom);
            check(ItemFingerprint.of(plain, registries) == ItemFingerprint.of(tagged, registries), "bits_item changed the hash");
        });
    }

    @GameTest
    public void rebuildKeepsCountAndWaitsAboveNewMaximum(GameTestHelper helper) {
        run(helper, registries -> {
            var built = new ItemStack(Items.STICK);
            check(rebuild(new ItemStack(Items.STICK, 20), built).getCount() == 20, "count changed");
            built.set(DataComponents.MAX_STACK_SIZE, 16);
            check(ItemUpdater.rebuild(new ItemStack(Items.STICK, 20), built, null, NO_KEPT).isEmpty(), "update did not wait");
            check(rebuild(new ItemStack(Items.STICK, 16), built).getCount() == 16, "count at the maximum changed");
        });
    }

    @GameTest
    public void rebuildWritesGivenCustomData(GameTestHelper helper) {
        run(helper, registries -> {
            var data = new CompoundTag();
            data.putString("biomebattle:water_level", "250");
            data.putString("other:root", "kept");
            var result = ItemUpdater.rebuild(new ItemStack(Items.STICK), new ItemStack(Items.STICK), data, NO_KEPT).orElseThrow();
            check(data.equals(java.util.Objects.requireNonNull(result.get(DataComponents.CUSTOM_DATA)).copyTag()), "custom data not written");
            check(rebuild(new ItemStack(Items.STICK), new ItemStack(Items.STICK)).get(DataComponents.CUSTOM_DATA) == null, "no data left custom data");
        });
    }

    @GameTest
    public void rebuildCapsDamageBelowNewMaximum(GameTestHelper helper) {
        run(helper, registries -> {
            var built = new ItemStack(Items.STICK);
            built.set(DataComponents.MAX_DAMAGE, 100);
            built.set(DataComponents.DAMAGE, 0);
            var high = new ItemStack(Items.STICK);
            high.set(DataComponents.MAX_DAMAGE, 250);
            high.set(DataComponents.DAMAGE, 200);
            check(rebuild(high, built).getOrDefault(DataComponents.DAMAGE, 0) == 99, "damage above the maximum not capped");
            var low = new ItemStack(Items.STICK);
            low.set(DataComponents.MAX_DAMAGE, 250);
            low.set(DataComponents.DAMAGE, 30);
            check(rebuild(low, built).getOrDefault(DataComponents.DAMAGE, 0) == 30, "damage below the maximum changed");
        });
    }

    @GameTest
    public void rebuildKeepsNameAndRepairCost(GameTestHelper helper) {
        run(helper, registries -> {
            var old = new ItemStack(Items.STICK);
            old.set(DataComponents.CUSTOM_NAME, Component.literal("Ruby"));
            old.set(DataComponents.REPAIR_COST, 4);
            var result = rebuild(old, new ItemStack(Items.STICK));
            check(Objects.equals(result.get(DataComponents.CUSTOM_NAME), old.get(DataComponents.CUSTOM_NAME)), "custom name lost");
            check(Objects.equals(result.get(DataComponents.REPAIR_COST), 4), "repair cost lost");
        });
    }

    @GameTest
    public void rebuildKeepsContainerBundleAndChargedProjectiles(GameTestHelper helper) {
        run(helper, registries -> {
            var apple = new ItemStackTemplate(Items.APPLE);
            var old = new ItemStack(Items.STICK);
            old.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.APPLE))));
            old.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(apple)));
            old.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
            var result = rebuild(old, new ItemStack(Items.STICK));
            check(Objects.equals(result.get(DataComponents.CONTAINER), old.get(DataComponents.CONTAINER)), "container lost");
            check(Objects.equals(result.get(DataComponents.BUNDLE_CONTENTS), old.get(DataComponents.BUNDLE_CONTENTS)), "bundle lost");
            check(Objects.equals(result.get(DataComponents.CHARGED_PROJECTILES), old.get(DataComponents.CHARGED_PROJECTILES)), "charged projectiles lost");
        });
    }

    @GameTest
    public void rebuildMergesEnchantmentsAtHighestLevel(GameTestHelper helper) {
        run(helper, registries -> {
            var enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
            var sharpness = enchantments.getOrThrow(Enchantments.SHARPNESS);
            var protection = enchantments.getOrThrow(Enchantments.PROTECTION);
            var old = new ItemStack(Items.STICK);
            old.set(DataComponents.ENCHANTMENTS, enchanted(sharpness, 2, protection, 3));
            var built = new ItemStack(Items.STICK);
            built.set(DataComponents.ENCHANTMENTS, enchanted(sharpness, 4));
            var result = rebuild(old, built).get(DataComponents.ENCHANTMENTS);
            check(result != null && result.getLevel(sharpness) == 4, "higher built level lost");
            check(result != null && result.getLevel(protection) == 3, "stored enchantment lost");
            old.set(DataComponents.ENCHANTMENTS, enchanted(sharpness, 5));
            var higher = rebuild(old, built).get(DataComponents.ENCHANTMENTS);
            check(higher != null && higher.getLevel(sharpness) == 5, "higher stored level lost");
        });
    }

    @GameTest
    public void rebuildKeepsListedComponents(GameTestHelper helper) {
        run(helper, registries -> {
            var old = new ItemStack(Items.STICK);
            old.set(DataComponents.DYED_COLOR, new DyedItemColor(0xFF0000));
            check(Objects.equals(ItemUpdater.rebuild(old, new ItemStack(Items.STICK), null, Set.of(DataComponents.DYED_COLOR)).orElseThrow().get(DataComponents.DYED_COLOR), old.get(DataComponents.DYED_COLOR)), "listed component lost");
            check(rebuild(old, new ItemStack(Items.STICK)).get(DataComponents.DYED_COLOR) == null, "unlisted component kept");
        });
    }

    @GameTest
    public void rebuildTakesOtherComponentsFromDefinition(GameTestHelper helper) {
        run(helper, registries -> {
            var old = new ItemStack(Items.APPLE);
            old.set(DataComponents.FOOD, food(1));
            var built = new ItemStack(Items.APPLE);
            built.set(DataComponents.FOOD, food(4));
            check(java.util.Objects.requireNonNull(rebuild(old, built).get(DataComponents.FOOD)).nutrition() == 4, "definition value not used");
        });
    }

    private static ItemStack rebuild(ItemStack old, ItemStack built) {
        return ItemUpdater.rebuild(old, built, null, NO_KEPT).orElseThrow();
    }

    private static ItemEnchantments enchanted(Holder<Enchantment> enchantment, int level) {
        var mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        mutable.set(enchantment, level);
        return mutable.toImmutable();
    }

    private static ItemEnchantments enchanted(Holder<Enchantment> first, int firstLevel, Holder<Enchantment> second, int secondLevel) {
        var mutable = new ItemEnchantments.Mutable(enchanted(first, firstLevel));
        mutable.set(second, secondLevel);
        return mutable.toImmutable();
    }

    private static FoodProperties food(int nutrition) {
        return new FoodProperties(nutrition, 0.3F, false);
    }

    private static void run(GameTestHelper helper, Consumer<RegistryAccess> scenario) {
        try {
            scenario.accept(helper.getLevel().registryAccess());
        } catch (AssertionError error) {
            helper.fail(Component.literal(String.valueOf(error.getMessage())));
        }
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
