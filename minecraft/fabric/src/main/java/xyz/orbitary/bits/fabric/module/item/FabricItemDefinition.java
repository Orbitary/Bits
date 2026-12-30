/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.item.ItemDefinition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The Fabric description of a custom item: the vanilla item it is built from, the components set on it, and the edits
 * that run last. Stacks are built once per definition, so nothing here is registered in a vanilla registry.
 *
 * @since 0.4.0
 */
public final class FabricItemDefinition extends ItemDefinition<FabricItemDefinition> {
    private final List<Consumer<ItemStack>> components = new ArrayList<>();
    private final List<Consumer<ItemStack>> edits = new ArrayList<>();
    private final Set<DataComponentType<?>> keptTypes = new HashSet<>();
    private @Nullable Item base;

    FabricItemDefinition() {}

    /**
     * Sets the vanilla item that the stacks are built from. Required.
     *
     * @param item the vanilla item
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public FabricItemDefinition base(Item item) {
        base = item;
        return this;
    }

    /**
     * Sets a component on every stack built from this definition.
     *
     * @param type  the component type
     * @param value the component value
     * @param <T>   the component value type
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public <T> FabricItemDefinition component(DataComponentType<T> type, T value) {
        components.add(stack -> stack.set(type, value));
        return this;
    }

    /**
     * Keeps the given components of a stored stack when the stack is updated, for example a colour set at runtime.
     *
     * @param types the component types to keep
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public FabricItemDefinition keep(DataComponentType<?>... types) {
        keptTypes.addAll(Arrays.asList(types));
        return this;
    }

    /**
     * Changes a built stack after all components are set. The change is part of the stack's hash.
     *
     * @param edit the change to the stack
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public FabricItemDefinition edit(Consumer<ItemStack> edit) {
        edits.add(edit);
        return this;
    }

    ItemStack newStack() {
        if (base == null) throw new IllegalStateException("The custom item has no base item");
        ItemStack stack = new ItemStack(base);
        components.forEach(component -> component.accept(stack));
        return stack;
    }

    void applyEdits(ItemStack stack) {
        edits.forEach(edit -> edit.accept(stack));
    }

    Set<DataComponentType<?>> kept() {
        return Set.copyOf(keptTypes);
    }
}
