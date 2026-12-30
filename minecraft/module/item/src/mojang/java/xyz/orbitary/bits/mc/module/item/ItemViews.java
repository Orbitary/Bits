/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class ItemViews {
    private static volatile @Nullable ItemView view;

    private ItemViews() {}

    public static void install(ItemView installed) {
        view = installed;
    }

    public static ItemStack render(ItemStack stack, ServerPlayer viewer) {
        ItemView current = view;
        return current == null ? stack : current.render(stack, viewer);
    }

    public static ContainerSynchronizer wrap(ContainerSynchronizer vanilla, ServerPlayer viewer) {
        ItemView current = view;
        return current == null || vanilla instanceof ViewSynchronizer ? vanilla : new ViewSynchronizer(vanilla, current, viewer);
    }

    /**
     * Cleans a stack that a creative client sent.
     *
     * @return whether the client now shows something else than it should
     */
    public static boolean strip(ItemStack stack, ServerPlayer viewer) {
        ItemView current = view;
        if (current == null || stack.isEmpty() || !current.handles(stack)) return false;
        ItemStack shown = stack.copy();
        current.strip(stack);
        return !ItemStack.matches(shown, current.render(stack, viewer));
    }
}
