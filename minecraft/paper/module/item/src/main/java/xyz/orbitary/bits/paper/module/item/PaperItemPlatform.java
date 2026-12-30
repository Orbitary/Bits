/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import io.papermc.paper.adventure.PaperAdventure;
import io.papermc.paper.datacomponent.DataComponentType;
import net.kyori.adventure.text.Component;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import xyz.orbitary.bits.mc.module.item.ItemPlatform;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.LoreLayout;
import xyz.orbitary.bits.module.item.StackValue;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

final class PaperItemPlatform implements ItemPlatform<PaperItemDefinition> {

    private final LoreLayout layout;
    private Consumer<? super PaperItemDefinition> defaults = item -> {};

    PaperItemPlatform(LoreLayout layout) {
        this.layout = layout;
    }

    void defaults(Consumer<? super PaperItemDefinition> defaults) {
        this.defaults = defaults;
    }

    @Override
    public PaperItemDefinition definition(CustomItem<PaperItemDefinition> item) {
        PaperItemDefinition definition = new PaperItemDefinition();
        defaults.accept(definition);
        item.defineOn(definition);
        return definition;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ItemStack build(PaperItemDefinition definition) {
        org.bukkit.inventory.ItemStack stack = new org.bukkit.inventory.ItemStack(definition.material());
        definition.applyComponents(stack);
        for (var entry : definition.values().entrySet()) {
            if (entry.getKey() instanceof StackValue<?, ?> value) ((StackValue<org.bukkit.inventory.ItemStack, Object>) value).apply(stack, entry.getValue());
        }
        definition.applyEdits(stack);
        return CraftItemStack.asNMSCopy(stack);
    }

    @Override
    public RegistryAccess registries() {
        return MinecraftServer.getServer().registryAccess();
    }

    @Override
    public net.minecraft.network.chat.Component toComponent(Component component) {
        return PaperAdventure.asVanilla(component);
    }

    @Override
    public LoreLayout layout() {
        return layout;
    }

    @Override
    public Set<net.minecraft.core.component.DataComponentType<?>> kept(PaperItemDefinition definition) {
        Set<net.minecraft.core.component.DataComponentType<?>> types = new HashSet<>();
        for (DataComponentType type : definition.kept()) {
            types.add(nms(type));
        }
        return types;
    }

    private static net.minecraft.core.component.DataComponentType<?> nms(DataComponentType type) {
        net.minecraft.core.component.DataComponentType<?> nms = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(Identifier.parse(type.key().asString()));
        if (nms == null) throw new IllegalStateException("Unknown data component " + type.key());
        return nms;
    }
}
