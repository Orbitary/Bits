/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * One item placed in a window. It keeps the cooldown per viewer and the press animation. The same live item may sit
 * in several layers or slots.
 *
 * @param <I> the platform item type
 *
 * @since 0.4.0
 */
public final class LiveGuiItem<I> {
    private final Supplier<? extends @Nullable I> item;
    private final Supplier<? extends @Nullable List<GuiComponent>> components;
    private final Consumer<ClickContext<I>> onClick;
    private final int cooldown;
    private final int pressTicks;
    private final BooleanSupplier locked;
    private final Supplier<? extends Collection<String>> stateNames;
    private final Map<UUID, Long> lastClicks = new ConcurrentHashMap<>();
    private volatile long pressedUntil;

    LiveGuiItem(
      Supplier<? extends @Nullable I> item,
      Supplier<? extends @Nullable List<GuiComponent>> components,
      Consumer<ClickContext<I>> onClick,
      int cooldown,
      int pressTicks,
      BooleanSupplier locked,
      Supplier<? extends Collection<String>> stateNames
    ) {
        this.item = item;
        this.components = components;
        this.onClick = onClick;
        this.cooldown = cooldown;
        this.pressTicks = pressTicks;
        this.locked = locked;
        this.stateNames = stateNames;
    }

    @Nullable I item() {
        return item.get();
    }

    List<GuiComponent> components() {
        var glyphs = components.get();
        return glyphs == null ? List.of() : List.copyOf(glyphs);
    }

    List<String> states(long tick) {
        List<String> names = new ArrayList<>(stateNames.get());
        if (locked.getAsBoolean()) {
            names.add("locked");
        } else if (tick < pressedUntil) {
            names.add("pressed");
        }
        return List.copyOf(names);
    }

    boolean canClick(UUID viewer, long tick) {
        if (locked.getAsBoolean()) return false;
        Long last = lastClicks.get(viewer);
        return last == null || tick - last >= cooldown;
    }

    long click(ClickContext<I> context, long tick) {
        lastClicks.put(context.viewer().uuid(), tick);
        pressedUntil = tick + pressTicks;
        onClick.accept(context);
        return pressTicks > 0 ? pressedUntil : Long.MAX_VALUE;
    }

}
