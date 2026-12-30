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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import xyz.orbitary.bits.mc.module.item.ItemTag;
import xyz.orbitary.bits.module.item.ItemData;

import java.util.Map;
import java.util.Optional;

public final class ItemTagGameTest {

    @GameTest
    public void roundTripKeepsEveryField(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.APPLE);
        ItemTag tag = banana();
        tag.write(stack);
        assertSame(helper, ItemTag.read(stack), tag);
        helper.succeed();
    }

    @GameTest
    public void foreignRootsSurvive(GameTestHelper helper) {
        ItemStack stack = stackWith(foreignRoots());
        banana().write(stack);
        CompoundTag root = java.util.Objects.requireNonNull(stack.get(DataComponents.CUSTOM_DATA)).copyTag();
        helper.assertTrue(root.getString("other_mod").isPresent(), "foreign string root was lost");
        helper.assertTrue(root.getCompound("PublicBukkitValues").isPresent(), "PublicBukkitValues was lost");
        assertSame(helper, ItemTag.read(stack), banana());
        helper.succeed();
    }

    @GameTest
    public void clearKeepsForeignRoots(GameTestHelper helper) {
        ItemStack stack = stackWith(foreignRoots());
        banana().write(stack);
        ItemTag.clear(stack);
        CompoundTag root = java.util.Objects.requireNonNull(stack.get(DataComponents.CUSTOM_DATA)).copyTag();
        helper.assertTrue(ItemTag.read(stack).isEmpty(), "identity was not cleared");
        helper.assertTrue(root.getString("other_mod").isPresent(), "foreign string root was lost");
        helper.succeed();
    }

    @GameTest
    public void componentGoesWhenNothingIsLeft(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.APPLE);
        banana().write(stack);
        ItemTag.clear(stack);
        helper.assertTrue(stack.get(DataComponents.CUSTOM_DATA) == null, "custom data component was kept empty");
        helper.succeed();
    }

    @GameTest
    public void malformedTagIsNoItem(GameTestHelper helper) {
        CompoundTag notCompound = new CompoundTag();
        notCompound.putString("bits_item", "oops");
        CompoundTag missingHash = new CompoundTag();
        missingHash.put("bits_item", itemTag(false, 1));
        helper.assertTrue(ItemTag.read(stackWith(notCompound)).isEmpty(), "a string root was read as an item");
        helper.assertTrue(ItemTag.read(stackWith(missingHash)).isEmpty(), "a tag without hash was read as an item");
        helper.succeed();
    }

    @GameTest
    public void newerFormatIsRead(GameTestHelper helper) {
        CompoundTag root = new CompoundTag();
        root.put("bits_item", itemTag(true, 7));
        ItemStack stack = stackWith(root);
        Optional<ItemTag> read = ItemTag.read(stack);
        helper.assertTrue(read.isPresent(), "a newer tag was not read");
        helper.assertValueEqual(read.get().version(), 7, "version");
        read.get().write(stack);
        helper.assertValueEqual(ItemTag.read(stack).get().version(), 7, "version after rewrite");
        helper.succeed();
    }

    private static void assertSame(GameTestHelper helper, Optional<ItemTag> actual, ItemTag expected) {
        helper.assertTrue(actual.isPresent(), "identity is missing");
        ItemTag tag = actual.get();
        helper.assertValueEqual(tag.id(), expected.id(), "id");
        helper.assertValueEqual(tag.hash(), expected.hash(), "hash");
        helper.assertValueEqual(tag.version(), expected.version(), "version");
        helper.assertValueEqual(tag.data().asMap(), expected.data().asMap(), "data");
    }

    private static ItemTag banana() {
        return new ItemTag(
            Key.key("biomebattle:banana"),
            1234,
            2,
            ItemData.of(Map.of(Key.key("biomebattle:water_level"), "250"))
        );
    }

    private static CompoundTag foreignRoots() {
        CompoundTag root = new CompoundTag();
        root.putString("other_mod", "kept");
        CompoundTag bukkit = new CompoundTag();
        bukkit.putInt("level", 3);
        root.put("PublicBukkitValues", bukkit);
        return root;
    }

    private static CompoundTag itemTag(boolean withHash, int version) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "biomebattle:banana");
        if (withHash) tag.putInt("hash", 1234);
        tag.putInt("version", version);
        tag.put("data", new CompoundTag());
        return tag;
    }

    private static ItemStack stackWith(CompoundTag root) {
        ItemStack stack = new ItemStack(Items.APPLE);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, root);
        return stack;
    }
}
