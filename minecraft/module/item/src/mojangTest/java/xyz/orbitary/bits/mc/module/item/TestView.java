/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.kyori.adventure.text.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import xyz.orbitary.bits.module.item.ItemDefinition;
import xyz.orbitary.bits.module.item.ItemValue;
import xyz.orbitary.bits.module.item.LoreComponent;
import xyz.orbitary.bits.module.item.LoreContext;
import xyz.orbitary.bits.module.item.LoreLayout;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

final class TestView implements ItemView {
    private static final String KEY = "bits_item";
    private static final LoreLayout LAYOUT = new LoreLayout();
    private static final List<LoreComponent> LORE = List.of(
      new LoreComponent.Section(Component.text("INFO"), List.of(
        new LoreComponent.Dynamic(context -> List.of(new LoreComponent.Line(Component.text("language " + context.locale().getLanguage()))))
      ))
    );

    private final Function<Component, net.minecraft.network.chat.Component> toVanilla;
    int renders;

    TestView(Function<Component, net.minecraft.network.chat.Component> toVanilla) {
        this.toVanilla = toVanilla;
    }

    static ItemStack item(Item base, int count) {
        ItemStack stack = new ItemStack(base, count);
        CompoundTag tag = new CompoundTag();
        tag.putString(KEY, "bb:speed_rune");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    @Override
    public boolean handles(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(KEY);
    }

    @Override
    public Object key(ServerPlayer viewer) {
        return viewer.clientInformation().language();
    }

    @Override
    public void decorate(ItemStack copy, ServerPlayer viewer) {
        renders++;
        copy.set(DataComponents.ITEM_NAME, toVanilla.apply(Component.text("Speed Rune")));
        Definition definition = new Definition().lore(LORE);
        copy.set(DataComponents.LORE, new ItemLore(LAYOUT.compose(definition, context(viewer, copy)).stream().map(toVanilla).toList()));
    }

    @Override
    public void strip(ItemStack stack) {
        ItemStack template = new ItemStack(stack.getItem());
        stack.set(DataComponents.ITEM_NAME, template.get(DataComponents.ITEM_NAME));
        stack.set(DataComponents.LORE, template.get(DataComponents.LORE));
    }

    private static LoreContext context(ServerPlayer player, ItemStack stack) {
        return new LoreContext() {
            @Override
            public UUID viewer() {
                return player.getUUID();
            }

            @Override
            public Locale locale() {
                return Locale.forLanguageTag(player.clientInformation().language().replace('_', '-'));
            }

            @Override
            public int amount() {
                return stack.getCount();
            }

            @Override
            public <T> T get(ItemValue<T> value) {
                return value.defaultValue();
            }

            @Override
            public <S> S stack(Class<S> type) {
                return type.cast(stack);
            }
        };
    }

    private static final class Definition extends ItemDefinition<Definition> {}
}
