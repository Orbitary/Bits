/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The definition of an item in a window. Each window gets its own {@link LiveGuiItem} from {@link #createInstance()}.
 * <p>
 * The factories take the item first, so the item type is inferred from it: {@code GuiItem.button(stack)}.
 *
 * @param <I> the platform item type
 *
 * @since 0.4.0
 */
@FunctionalInterface
public interface GuiItem<I> {

    /**
     * @return a new live instance of this item, with its own cooldown and press state
     *
     * @since 0.4.0
     */
    LiveGuiItem<I> createInstance();

    /**
     * Starts a basic item, which shows an item and runs a handler on click.
     *
     * @param item the item to show
     * @param <T>  the platform item type
     *
     * @return the builder
     *
     * @since 0.4.0
     */
    static <T> BasicBuilder<T> basic(T item) {
        return new BasicBuilder<>(() -> item);
    }

    /**
     * Starts a basic item whose shown item is read on every render. A null item leaves the slot empty.
     *
     * @param item the supplier of the item to show
     * @param <T>  the platform item type
     *
     * @return the builder
     *
     * @since 0.4.0
     */
    static <T> BasicBuilder<T> basic(Supplier<? extends @Nullable T> item) {
        return new BasicBuilder<>(item);
    }

    /**
     * Starts a button, which is a basic item that can be locked and shows a press animation.
     *
     * @param item the item to show
     * @param <T>  the platform item type
     *
     * @return the builder
     *
     * @since 0.4.0
     */
    static <T> ButtonBuilder<T> button(T item) {
        return new ButtonBuilder<>(() -> item);
    }

    /**
     * Starts a button whose shown item is read on every render. A null item leaves the slot empty.
     *
     * @param item the supplier of the item to show
     * @param <T>  the platform item type
     *
     * @return the builder
     *
     * @since 0.4.0
     */
    static <T> ButtonBuilder<T> button(Supplier<? extends @Nullable T> item) {
        return new ButtonBuilder<>(item);
    }


    /**
     * Builds a basic item. A click is ignored while the cooldown runs, which is one tick by default.
     *
     * @param <T> the platform item type
     *
     * @since 0.4.0
     */
    final class BasicBuilder<T> {
        private final Supplier<? extends @Nullable T> item;
        private Supplier<? extends @Nullable List<GuiComponent>> components = () -> null;
        private Consumer<ClickContext<T>> onClick = _ -> {};
        private int cooldown = 1;

        private BasicBuilder(Supplier<? extends @Nullable T> item) {
            this.item = item;
        }

        /**
         * @param components the glyphs drawn over the item in the title
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public BasicBuilder<T> component(List<GuiComponent> components) {
            return component(() -> components);
        }

        /**
         * @param components the supplier of the glyphs, read on every render
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public BasicBuilder<T> component(Supplier<? extends @Nullable List<GuiComponent>> components) {
            this.components = components;
            return this;
        }

        /**
         * Adds a click handler. Handlers run in the order they were added.
         *
         * @param handler the handler
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public BasicBuilder<T> onClick(Consumer<? super ClickContext<T>> handler) {
            this.onClick = this.onClick.andThen(handler);
            return this;
        }

        /**
         * @param ticks the ticks a viewer must wait between clicks, zero or more
         *
         * @return this builder
         *
         * @throws IllegalArgumentException if the ticks are negative
         *
         * @since 0.4.0
         */
        public BasicBuilder<T> cooldown(int ticks) {
            if (ticks < 0) throw new IllegalArgumentException("Cooldown must not be negative: " + ticks);
            this.cooldown = ticks;
            return this;
        }

        /**
         * @return the item definition
         *
         * @since 0.4.0
         */
        public GuiItem<T> build() {
            var item = this.item;
            var components = this.components;
            var onClick = this.onClick;
            var cooldown = this.cooldown;
            return () -> new LiveGuiItem<>(item, components, onClick, cooldown, 0, () -> false, () -> List.of());
        }

    }


    /**
     * Builds a button. A locked button ignores clicks. A click starts a press animation that lasts
     * {@link #duration(int)} ticks and does not block further clicks.
     *
     * @param <T> the platform item type
     *
     * @since 0.4.0
     */
    final class ButtonBuilder<T> {
        private final Supplier<? extends @Nullable T> item;
        private Supplier<? extends @Nullable List<GuiComponent>> components = () -> null;
        private Consumer<ClickContext<T>> onClick = _ -> {};
        private int cooldown = 1;
        private int duration = 5;
        private BooleanSupplier locked = () -> false;
        private Supplier<? extends Collection<String>> states = () -> List.of();

        private ButtonBuilder(Supplier<? extends @Nullable T> item) {
            this.item = item;
        }

        /**
         * @param components the glyphs drawn over the item in the title
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public ButtonBuilder<T> component(List<GuiComponent> components) {
            return component(() -> components);
        }

        /**
         * @param components the supplier of the glyphs, read on every render
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public ButtonBuilder<T> component(Supplier<? extends @Nullable List<GuiComponent>> components) {
            this.components = components;
            return this;
        }

        /**
         * Adds a click handler. Handlers run in the order they were added.
         *
         * @param handler the handler
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public ButtonBuilder<T> onClick(Consumer<? super ClickContext<T>> handler) {
            this.onClick = this.onClick.andThen(handler);
            return this;
        }

        /**
         * @param ticks the ticks a viewer must wait between clicks, zero or more
         *
         * @return this builder
         *
         * @throws IllegalArgumentException if the ticks are negative
         *
         * @since 0.4.0
         */
        public ButtonBuilder<T> cooldown(int ticks) {
            if (ticks < 0) throw new IllegalArgumentException("Cooldown must not be negative: " + ticks);
            this.cooldown = ticks;
            return this;
        }

        /**
         * @param ticks the length of the press animation, zero for none
         *
         * @return this builder
         *
         * @throws IllegalArgumentException if the ticks are negative
         *
         * @since 0.4.0
         */
        public ButtonBuilder<T> duration(int ticks) {
            if (ticks < 0) throw new IllegalArgumentException("Press duration must not be negative: " + ticks);
            this.duration = ticks;
            return this;
        }

        /**
         * @param locked whether the button is locked, read on every render and click
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public ButtonBuilder<T> locked(BooleanSupplier locked) {
            this.locked = locked;
            return this;
        }

        /**
         * @param states the supplier of the state names, such as {@code glow}, read on every render
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public ButtonBuilder<T> states(Supplier<? extends Collection<String>> states) {
            this.states = states;
            return this;
        }

        /**
         * @return the item definition
         *
         * @since 0.4.0
         */
        public GuiItem<T> build() {
            var item = this.item;
            var components = this.components;
            var onClick = this.onClick;
            var cooldown = this.cooldown;
            var duration = this.duration;
            var locked = this.locked;
            var states = this.states;
            return () -> new LiveGuiItem<>(item, components, onClick, cooldown, duration, locked, states);
        }

    }

}
