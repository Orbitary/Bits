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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Factories for the layers of a window.
 *
 * @since 0.4.0
 */
public final class GuiLayers {

    private GuiLayers() {}


    /**
     * The direction of a page arrow.
     *
     * @since 0.4.0
     */
    public enum PaginationDirection {
        UP,
        DOWN,
        LEFT,
        RIGHT
    }


    /**
     * Starts a paged layer over a fixed list of items.
     *
     * @param items the items, one live instance each
     * @param <I>   the platform item type
     *
     * @return the builder
     *
     * @since 0.4.0
     */
    public static <I> Pagination<I> pagination(List<? extends LiveGuiItem<I>> items) {
        return pagination(() -> items);
    }

    /**
     * Starts a paged layer whose items are read on every render, so content changes show after the window is dirty.
     *
     * @param items the supplier of the items
     * @param <I>   the platform item type
     *
     * @return the builder
     *
     * @since 0.4.0
     */
    public static <I> Pagination<I> pagination(Supplier<? extends List<? extends LiveGuiItem<I>>> items) {
        return new Pagination<>(items);
    }

    /**
     * Builds a paged layer. The page is clamped into range on every render, and the arrows are locked at the ends
     * unless the layer loops.
     *
     * @param <I> the platform item type
     *
     * @since 0.4.0
     */
    public static final class Pagination<I> {
        private final Supplier<? extends List<? extends LiveGuiItem<I>>> items;
        private final List<GuiSlot> contentSlots = new ArrayList<>();
        private final List<Arrow<I>> arrows = new ArrayList<>();
        private @Nullable GuiItem<I> emptySlot;
        private boolean loopable = false;
        private GuiProperty<Integer> page = GuiProperty.of(0);

        private Pagination(Supplier<? extends List<? extends LiveGuiItem<I>>> items) {
            this.items = items;
        }

        /**
         * @param slots the content slots, in reading order
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public Pagination<I> slots(Collection<? extends GuiSlot> slots) {
            contentSlots.addAll(slots);
            return this;
        }

        /**
         * @param slots the content slots, in reading order
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public Pagination<I> slots(GuiSlot... slots) {
            return slots(List.of(slots));
        }

        /**
         * Adds an arrow item that turns the page in the given direction.
         *
         * @param direction the direction
         * @param item      the item to show, which is not a default
         * @param slots     the slots that show the arrow
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public Pagination<I> arrow(PaginationDirection direction, I item, Collection<? extends GuiSlot> slots) {
            arrows.add(new Arrow<>(delta(direction), item, List.copyOf(slots)));
            return this;
        }

        /**
         * Adds an arrow item that turns the page in the given direction.
         *
         * @param direction the direction
         * @param item      the item to show
         * @param slots     the slots that show the arrow
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public Pagination<I> arrow(PaginationDirection direction, I item, GuiSlot... slots) {
            return arrow(direction, item, List.of(slots));
        }

        /**
         * @param item the item shown in content slots that have no content, or null for none
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public Pagination<I> emptySlot(@Nullable GuiItem<I> item) {
            this.emptySlot = item;
            return this;
        }

        /**
         * @param loopable whether the last page is followed by the first, and the reverse
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public Pagination<I> loopable(boolean loopable) {
            this.loopable = loopable;
            return this;
        }

        /**
         * @param page the property that holds the page index, starting at zero
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public Pagination<I> page(GuiProperty<Integer> page) {
            this.page = page;
            return this;
        }

        /**
         * @return the layer
         *
         * @throws IllegalStateException if there are no content slots
         *
         * @since 0.4.0
         */
        public GuiLayer<I> build() {
            if (contentSlots.isEmpty()) throw new IllegalStateException("A pagination needs at least one content slot");

            GuiLayer<I> layer = GuiLayer.empty();
            var empty = emptySlot;
            if (empty != null) layer.addChild(filled(empty).slots(contentSlots).build());

            GuiLayer<I> content = GuiLayer.<I>empty().depend(page);
            content.refreshWith(() -> content.replaceItems(pageItems()));
            layer.addChild(content);

            GuiLayer<I> arrowLayer = GuiLayer.<I>empty().depend(page);
            for (Arrow<I> arrow : arrows) {
                int delta = arrow.delta();
                GuiItem<I> definition = GuiItem.button(arrow.item())
                  .locked(() -> blocked(delta))
                  .onClick(_ -> turn(delta))
                  .build();
                arrow.slots().forEach(slot -> arrowLayer.setItem(slot, definition));
            }
            layer.addChild(arrowLayer);

            return layer;
        }

        private Map<GuiSlot, LiveGuiItem<I>> pageItems() {
            List<? extends LiveGuiItem<I>> all = items.get();
            int first = currentPage(all.size()) * contentSlots.size();
            Map<GuiSlot, LiveGuiItem<I>> result = new HashMap<>();
            for (int i = 0; i < contentSlots.size() && first + i < all.size(); i++) {
                result.put(contentSlots.get(i), all.get(first + i));
            }
            return result;
        }

        private int pageCount(int size) {
            return Math.max(1, (size + contentSlots.size() - 1) / contentSlots.size());
        }

        private int currentPage(int size) {
            int pages = pageCount(size);
            int value = page.get();
            return loopable ? Math.floorMod(value, pages) : Math.clamp(value, 0, pages - 1);
        }

        private boolean blocked(int delta) {
            if (loopable) return false;
            int size = items.get().size();
            int next = currentPage(size) + delta;
            return next < 0 || next >= pageCount(size);
        }

        private void turn(int delta) {
            int size = items.get().size();
            int pages = pageCount(size);
            int next = currentPage(size) + delta;
            page.set(loopable ? Math.floorMod(next, pages) : Math.clamp(next, 0, pages - 1));
        }

        private static int delta(PaginationDirection direction) {
            return switch (direction) {
                case LEFT, UP -> -1;
                case RIGHT, DOWN -> 1;
            };
        }

        private record Arrow<T>(int delta, T item, List<GuiSlot> slots) {}

    }


    /**
     * Starts a layer that fills slots with one item definition.
     *
     * @param item the item definition, one live instance per slot
     * @param <I>  the platform item type
     *
     * @return the builder
     *
     * @since 0.4.0
     */
    public static <I> Filled<I> filled(GuiItem<I> item) {
        return new Filled<>(item);
    }

    /**
     * Builds a layer that fills slots with one item definition.
     *
     * @param <I> the platform item type
     *
     * @since 0.4.0
     */
    public static final class Filled<I> {
        private final GuiItem<I> item;
        private final List<GuiSlot> slots = new ArrayList<>();

        private Filled(GuiItem<I> item) {
            this.item = item;
        }

        /**
         * @param slots the slots to fill
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public Filled<I> slots(Collection<? extends GuiSlot> slots) {
            this.slots.addAll(slots);
            return this;
        }

        /**
         * @param slots the slots to fill
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public Filled<I> slots(GuiSlot... slots) {
            return slots(List.of(slots));
        }

        /**
         * @return the layer
         *
         * @since 0.4.0
         */
        public GuiLayer<I> build() {
            GuiLayer<I> layer = GuiLayer.empty();
            slots.forEach(slot -> layer.setItem(slot, item));
            return layer;
        }

    }


    /**
     * Starts a layer that places items at random possible slots.
     *
     * @param items the live items to place
     * @param <I>   the platform item type
     *
     * @return the builder
     *
     * @since 0.4.0
     */
    public static <I> RandomlyDistributed<I> randomlyDistributed(List<? extends LiveGuiItem<I>> items) {
        return new RandomlyDistributed<>(items);
    }

    /**
     * Builds a layer that places a count of items at random slots, each slot and item used once.
     *
     * @param <I> the platform item type
     *
     * @since 0.4.0
     */
    public static final class RandomlyDistributed<I> {
        private final List<LiveGuiItem<I>> items;
        private final List<GuiSlot> slots = new ArrayList<>();
        private int count = 0;
        private RandomGenerator random = RandomGenerator.getDefault();

        private RandomlyDistributed(List<? extends LiveGuiItem<I>> items) {
            this.items = new ArrayList<>(items);
        }

        /**
         * @param slots the possible slots
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public RandomlyDistributed<I> possibleSlots(Collection<? extends GuiSlot> slots) {
            this.slots.addAll(slots);
            return this;
        }

        /**
         * @param slots the possible slots
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public RandomlyDistributed<I> possibleSlots(GuiSlot... slots) {
            return possibleSlots(List.of(slots));
        }

        /**
         * @param count the number of items to place, zero or more
         *
         * @return this builder
         *
         * @throws IllegalArgumentException if the count is negative
         *
         * @since 0.4.0
         */
        public RandomlyDistributed<I> count(int count) {
            if (count < 0) throw new IllegalArgumentException("Count must not be negative: " + count);
            this.count = count;
            return this;
        }

        /**
         * @param random the random source
         *
         * @return this builder
         *
         * @since 0.4.0
         */
        public RandomlyDistributed<I> random(RandomGenerator random) {
            this.random = random;
            return this;
        }

        /**
         * @return the layer
         *
         * @since 0.4.0
         */
        public GuiLayer<I> build() {
            GuiLayer<I> layer = GuiLayer.empty();
            List<GuiSlot> freeSlots = new ArrayList<>(slots);
            List<LiveGuiItem<I>> pool = new ArrayList<>(items);
            for (int i = 0; i < count && !freeSlots.isEmpty() && !pool.isEmpty(); i++) {
                layer.setLiveItem(freeSlots.remove(random.nextInt(freeSlots.size())), pool.remove(random.nextInt(pool.size())));
            }
            return layer;
        }

    }

}
