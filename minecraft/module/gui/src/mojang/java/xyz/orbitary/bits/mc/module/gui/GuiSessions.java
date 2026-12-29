/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.gui;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.gui.Gui;
import xyz.orbitary.bits.module.gui.GuiViewer;
import xyz.orbitary.bits.module.gui.Window;
import xyz.orbitary.bits.module.gui.WindowStack;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * The GUIs open for each player on a platform. Each player has one {@link WindowStack}, and the top window is the
 * one shown in the player's menu. A screen closed by the player ends every window of that player, while a step to
 * another window does not.
 *
 * @param <I> the platform item type
 *
 * @since 0.4.0
 */
public final class GuiSessions<I> {

    private final GuiPlatform<I> platform;
    private final Map<UUID, WindowStack<I>> stacks = new ConcurrentHashMap<>();
    private final Set<UUID> replacing = ConcurrentHashMap.newKeySet();

    private GuiSessions(GuiPlatform<I> platform) {
        this.platform = platform;
    }

    /**
     * @param platform the platform that opens and converts the menus
     * @param <I>      the platform item type
     *
     * @return the sessions of the platform
     *
     * @since 0.4.0
     */
    public static <I> GuiSessions<I> of(GuiPlatform<I> platform) {
        return new GuiSessions<>(platform);
    }

    /**
     * Builds a window of the GUI for the player, pushes it on top of the player's windows and shows it. The window
     * below is suspended.
     *
     * @param player the player
     * @param gui    the GUI
     *
     * @return the window that was shown
     *
     * @throws IllegalStateException if the GUI has glyphs but no glyph hook, which is thrown before the screen changes
     *
     * @since 0.4.0
     */
    public Window<I> open(ServerPlayer player, Gui<I> gui) {
        Window<I> window = gui.buildWindow(viewer(player));
        WindowStack<I> stack = stacks.computeIfAbsent(player.getUUID(), _ -> new WindowStack<>());
        stack.push(window);
        try {
            show(player, window);
        } catch (RuntimeException exception) {
            stack.back();
            throw exception;
        }
        return window;
    }

    /**
     * Closes the top window of the player and shows the one below it, with its current title. When no window is
     * below, the player's screen closes.
     *
     * @param player the player
     *
     * @since 0.4.0
     */
    public void back(ServerPlayer player) {
        WindowStack<I> stack = stacks.get(player.getUUID());
        if (stack == null) return;
        stack.back().ifPresentOrElse(window -> show(player, window), () -> closeGui(player));
    }

    /**
     * Closes every window of the player and the player's screen when it shows one of these GUIs.
     *
     * @param player the player
     *
     * @since 0.4.0
     */
    public void closeAll(ServerPlayer player) {
        WindowStack<I> stack = stacks.remove(player.getUUID());
        if (stack != null) stack.closeAll();
        closeGui(player);
    }

    /**
     * Marks the top window of every player dirty, so each re-renders on its next tick.
     *
     * @since 0.4.0
     */
    public void updateAll() {
        updateAll(_ -> true);
    }

    public void updateAll(Predicate<? super Window<I>> filter) {
        windows(filter).forEach(Window::markDirty);
    }

    public Optional<Window<I>> window(UUID player) {
        return Optional.ofNullable(stacks.get(player)).flatMap(WindowStack::top);
    }

    public List<Window<I>> windows(Predicate<? super Window<I>> filter) {
        return stacks.values().stream()
          .flatMap(stack -> stack.top().stream())
          .filter(filter)
          .toList();
    }

    /**
     * @return the number of players that have at least one open window
     *
     * @since 0.4.0
     */
    public int openWindows() {
        return (int) stacks.values().stream().filter(stack -> !stack.isEmpty()).count();
    }

    GuiPlatform<I> platform() {
        return platform;
    }

    void closed(ServerPlayer player) {
        if (replacing.contains(player.getUUID())) return;
        WindowStack<I> stack = stacks.remove(player.getUUID());
        if (stack != null) stack.closeAll();
        player.inventoryMenu.sendAllDataToRemote();
    }

    private void show(ServerPlayer player, Window<I> window) {
        UUID id = player.getUUID();
        OptionalInt opened;
        replacing.add(id);
        try {
            opened = platform.open(player, provider(player, window));
        } finally {
            replacing.remove(id);
        }
        if (opened.isEmpty()) abandon(player);
    }

    private void abandon(ServerPlayer player) {
        WindowStack<I> stack = stacks.remove(player.getUUID());
        if (stack != null) stack.closeAll();
        player.closeContainer();
        player.inventoryMenu.sendAllDataToRemote();
    }

    private void closeGui(ServerPlayer player) {
        if (player.containerMenu instanceof GuiMenu<?>) player.closeContainer();
    }

    private MenuProvider provider(ServerPlayer player, Window<I> window) {
        return new MenuProvider() {
            private @Nullable GuiMenu<I> menu;

            @Override
            public net.minecraft.network.chat.Component getDisplayName() {
                return Objects.requireNonNull(menu, "createMenu must run before getDisplayName").title();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player viewer) {
                menu = platform.menu(containerId, player, GuiSessions.this, window);
                return menu;
            }
        };
    }

    private static GuiViewer viewer(ServerPlayer player) {
        return new GuiViewer() {
            @Override
            public UUID uuid() {
                return player.getUUID();
            }

            @Override
            public Locale locale() {
                return Locale.forLanguageTag(player.clientInformation().language().replace('_', '-'));
            }

            @Override
            public <P> P as(Class<P> type) {
                return type.cast(player);
            }
        };
    }

}
