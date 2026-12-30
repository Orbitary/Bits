/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import net.kyori.adventure.text.Component;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import xyz.orbitary.bits.mc.module.item.ItemPlatform;
import xyz.orbitary.bits.mc.sendable.FabricComponents;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.LoreLayout;
import xyz.orbitary.bits.module.item.StackValue;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

final class FabricItemPlatform implements ItemPlatform<FabricItemDefinition> {
    private final MinecraftServer server;
    private final LoreLayout layout;
    private final List<Consumer<FabricItemDefinition>> defaults;

    FabricItemPlatform(MinecraftServer server, LoreLayout layout, List<Consumer<FabricItemDefinition>> defaults) {
        this.server = server;
        this.layout = layout;
        this.defaults = defaults;
    }

    @Override
    public FabricItemDefinition definition(CustomItem<FabricItemDefinition> item) {
        FabricItemDefinition definition = new FabricItemDefinition();
        defaults.forEach(preset -> preset.accept(definition));
        item.defineOn(definition);
        return definition;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ItemStack build(FabricItemDefinition definition) {
        ItemStack stack = definition.newStack();
        for (var entry : definition.values().entrySet()) {
            if (entry.getKey() instanceof StackValue<?, ?> value) ((StackValue<ItemStack, Object>) value).apply(stack, entry.getValue());
        }
        definition.applyEdits(stack);
        return stack;
    }

    @Override
    public RegistryAccess registries() {
        return server.registryAccess();
    }

    @Override
    public net.minecraft.network.chat.Component toComponent(Component component) {
        return FabricComponents.asVanilla(component);
    }

    @Override
    public LoreLayout layout() {
        return layout;
    }

    @Override
    public Set<DataComponentType<?>> kept(FabricItemDefinition definition) {
        return definition.kept();
    }
}
