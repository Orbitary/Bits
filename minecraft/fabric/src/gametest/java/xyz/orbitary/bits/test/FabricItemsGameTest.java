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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import xyz.orbitary.bits.fabric.module.item.FabricItem;
import xyz.orbitary.bits.fabric.module.item.FabricItemDefinition;
import xyz.orbitary.bits.fabric.module.item.FabricItems;
import xyz.orbitary.bits.module.item.LoreLayout;

import java.util.Set;
import java.util.stream.Collectors;

public final class FabricItemsGameTest {
    private static final Key PLAIN = Key.key("bits_test:plain");

    @GameTest
    public void leavesVanillaRegistriesAlone(GameTestHelper helper) {
        Set<String> items = namespaces(BuiltInRegistries.ITEM.keySet());
        Set<String> components = namespaces(BuiltInRegistries.DATA_COMPONENT_TYPE.keySet());
        start(helper, new Plain());
        helper.assertTrue(namespaces(BuiltInRegistries.ITEM.keySet()).equals(items), "item registry namespaces changed");
        helper.assertTrue(namespaces(BuiltInRegistries.DATA_COMPONENT_TYPE.keySet()).equals(components), "component registry namespaces changed");
        helper.succeed();
    }

    @GameTest
    public void buildsBaseAndComponents(GameTestHelper helper) {
        Plain plain = new Plain();
        FabricItems items = start(helper, plain);
        ItemStack stack = items.stack(plain);
        helper.assertTrue(stack.getItem() == Items.APPLE, "base item, saw " + stack.getItem());
        helper.assertTrue(stack.getMaxStackSize() == 8, "component, saw " + stack.getMaxStackSize());
        helper.assertTrue(items.item(stack).orElseThrow() == plain, "lookup finds the item");
        helper.succeed();
    }

    private static FabricItems start(GameTestHelper helper, Plain plain) {
        FabricItems items = new FabricItems("bits_test", new LoreLayout());
        items.registry().register(PLAIN, plain);
        items.start(helper.getLevel().getServer());
        return items;
    }

    private static Set<String> namespaces(Set<Identifier> keys) {
        return keys.stream().map(Identifier::getNamespace).collect(Collectors.toSet());
    }

    private static final class Plain extends FabricItem {

        @Override
        protected void define(FabricItemDefinition item) {
            item.base(Items.APPLE).component(DataComponents.MAX_STACK_SIZE, 8);
        }

    }

}
