/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import io.papermc.paper.datacomponent.DataComponentType;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.item.ItemDefinition;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The Paper description of an item. A new stack takes the base material, then the components and the stack values
 * of the definition, and the edits run last. Edits run on a Bukkit stack, so they may change its item meta.
 *
 * @since 0.4.0
 */
public final class PaperItemDefinition extends ItemDefinition<PaperItemDefinition> {
    private final List<Consumer<ItemStack>> components = new ArrayList<>();
    private final List<Consumer<ItemStack>> edits = new ArrayList<>();
    private final Set<DataComponentType> kept = new LinkedHashSet<>();
    private @Nullable Material base;

    PaperItemDefinition() {}

    /**
     * @param material the base material of the stack
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public PaperItemDefinition base(Material material) {
        base = material;
        return this;
    }

    /**
     * @param type  the component to set on the stack
     * @param value the value of the component
     * @param <T>   the value type
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public <T> PaperItemDefinition component(DataComponentType.Valued<T> type, T value) {
        components.add(stack -> stack.setData(type, value));
        return this;
    }

    /**
     * @param type the component to set on the stack
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public PaperItemDefinition component(DataComponentType.NonValued type) {
        components.add(stack -> stack.setData(type));
        return this;
    }

    /**
     * @param edit the change to the new stack, run after the components and the stack values
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public PaperItemDefinition edit(Consumer<ItemStack> edit) {
        edits.add(edit);
        return this;
    }

    /**
     * @param types the component types that an update copies from the stored stack when it has them
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public PaperItemDefinition keep(DataComponentType... types) {
        kept.addAll(List.of(types));
        return this;
    }

    void applyComponents(ItemStack stack) {
        components.forEach(component -> component.accept(stack));
    }

    void applyEdits(ItemStack stack) {
        edits.forEach(edit -> edit.accept(stack));
    }

    Material material() {
        if (base == null) throw new IllegalStateException("The item has no base material");
        return base;
    }

    Set<DataComponentType> kept() {
        return Set.copyOf(kept);
    }
}
