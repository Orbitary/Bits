/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.kyori.adventure.text.Component;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemDefinition;
import xyz.orbitary.bits.module.item.LoreLayout;

import java.util.Set;

/**
 * The part of a platform that the item engine needs: how definitions are made, how stacks are built and how text is
 * converted.
 *
 * @param <D> the platform definition type
 *
 * @since 0.4.0
 */
public interface ItemPlatform<D extends ItemDefinition<D>> {

    /**
     * @param item the custom item to describe
     *
     * @return a new definition with the item's {@code define} method run on it
     *
     * @since 0.4.0
     */
    D definition(CustomItem<D> item);

    /**
     * @param definition the definition to build from
     *
     * @return a new stack with the base item, the components and the stack values of the definition
     *
     * @since 0.4.0
     */
    ItemStack build(D definition);

    /**
     * @return the registries that encode the components of the stacks
     *
     * @since 0.4.0
     */
    RegistryAccess registries();

    /**
     * @param component the text to convert
     *
     * @return the text in the platform's own type
     *
     * @since 0.4.0
     */
    net.minecraft.network.chat.Component toComponent(Component component);

    /**
     * @return the layout that turns definitions into lore
     *
     * @since 0.4.0
     */
    LoreLayout layout();

    /**
     * @param definition the definition whose kept components are read
     *
     * @return the component types that an update copies from the stored stack when it has them
     *
     * @since 0.4.0
     */
    Set<DataComponentType<?>> kept(D definition);
}
