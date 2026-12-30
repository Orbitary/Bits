/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.hash.HashCode;
import com.mojang.serialization.DynamicOps;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.network.HashedPatchMap;
import net.minecraft.network.HashedStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.HashOps;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

final class ViewSynchronizer implements ContainerSynchronizer {
    private final ContainerSynchronizer vanilla;
    private final ItemView view;
    private final ServerPlayer viewer;
    private final HashedPatchMap.HashGenerator hasher;

    ViewSynchronizer(ContainerSynchronizer vanilla, ItemView view, ServerPlayer viewer) {
        this.vanilla = vanilla;
        this.view = view;
        this.viewer = viewer;
        DynamicOps<HashCode> ops = viewer.registryAccess().createSerializationContext(HashOps.CRC32C_INSTANCE);
        LoadingCache<TypedDataComponent<?>, Integer> hashes = CacheBuilder.newBuilder().maximumSize(256).build(new CacheLoader<>() {
            @Override
            public Integer load(TypedDataComponent<?> component) {
                return component.encodeValue(ops).getOrThrow(IllegalArgumentException::new).asInt();
            }
        });
        this.hasher = hashes::getUnchecked;
    }

    @Override
    public void sendInitialData(AbstractContainerMenu menu, List<ItemStack> items, ItemStack carried, int[] data) {
        vanilla.sendInitialData(menu, items.stream().map(item -> view.render(item, viewer)).toList(), view.render(carried, viewer), data);
    }

    @Override
    public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack item) {
        vanilla.sendSlotChange(menu, slot, view.render(item, viewer));
    }

    @Override
    public void sendCarriedChange(AbstractContainerMenu menu, ItemStack item) {
        vanilla.sendCarriedChange(menu, view.render(item, viewer));
    }

    @Override
    public void sendDataChange(AbstractContainerMenu menu, int id, int value) {
        vanilla.sendDataChange(menu, id, value);
    }

    @Override
    public RemoteSlot createSlot() {
        return new ViewSlot();
    }

    private final class ViewSlot extends RemoteSlot.Synchronized {
        private @Nullable ItemStack stored;
        private @Nullable Object key;

        private ViewSlot() {
            super(hasher);
        }

        @Override
        public void force(ItemStack outgoing) {
            super.force(view.render(outgoing, viewer));
            remember(outgoing);
        }

        @Override
        public void receive(HashedStack incoming) {
            super.receive(incoming);
            stored = null;
        }

        @Override
        public boolean matches(ItemStack local) {
            if (stored != null && view.key(viewer).equals(key) && ItemStack.matches(stored, local)) return true;
            if (!super.matches(view.render(local, viewer))) return false;
            remember(local);
            return true;
        }

        @Override
        public void copyFrom(RemoteSlot.Synchronized other) {
            super.copyFrom(other);
            stored = other instanceof ViewSlot slot ? slot.stored : null;
            key = other instanceof ViewSlot slot ? slot.key : null;
        }

        private void remember(ItemStack stack) {
            stored = stack.copy();
            key = view.key(viewer);
        }
    }
}
