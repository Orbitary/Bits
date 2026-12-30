/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import xyz.orbitary.bits.module.item.ItemDefinition;

final class EngineView<D extends ItemDefinition<D>> implements ItemView {
    private final ItemEngine<D> engine;

    EngineView(ItemEngine<D> engine) {
        this.engine = engine;
    }

    @Override
    public boolean handles(ItemStack stack) {
        return ItemTag.read(stack).isPresent();
    }

    @Override
    public Object key(ServerPlayer viewer) {
        return engine.viewKey(viewer);
    }

    @Override
    public void decorate(ItemStack copy, ServerPlayer viewer) {
        engine.decorate(copy, viewer);
    }

    @Override
    public void strip(ItemStack stack) {
        engine.strip(stack);
    }

    @Override
    public ItemStack render(ItemStack stack, ServerPlayer viewer) {
        return engine.render(stack, viewer);
    }
}
