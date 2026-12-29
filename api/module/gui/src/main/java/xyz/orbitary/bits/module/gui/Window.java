/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.util.component.Offset;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * One open GUI for one viewer. The owner calls {@link #render(long)} each tick and {@link #click(GuiSlot, ClickType, long)}
 * for each click. Ticks are the server ticks, and must not decrease.
 *
 * @param <I> the platform item type
 *
 * @since 0.4.0
 */
public final class Window<I> {
    private static final Comparator<GuiSlot> SLOT_ORDER = Comparator.comparing(GuiSlot::type).thenComparingInt(GuiSlot::index);

    private final Gui<I> gui;
    private final GuiViewer viewer;
    private final GuiLayer<I> root;
    private final Queue<Runnable> pending = new ConcurrentLinkedQueue<>();
    private final List<Runnable> unsubscribers = new ArrayList<>();
    private volatile State state = State.ACTIVE;
    private volatile boolean dirty = true;
    private volatile long renderAt = Long.MAX_VALUE;
    private final AtomicInteger holds = new AtomicInteger();

    Window(Gui<I> gui, GuiViewer viewer) {
        this.gui = gui;
        this.viewer = viewer;
        this.root = GuiLayer.root(this::markDirty);
    }

    /**
     * The lifecycle state of a window.
     *
     * @since 0.4.0
     */
    public enum State {
        ACTIVE,
        SUSPENDED,
        DESTROYED
    }

    /**
     * @return the definition of this window
     *
     * @since 0.4.0
     */
    public Gui<I> gui() {
        return gui;
    }

    /**
     * @return the viewer of this window
     *
     * @since 0.4.0
     */
    public GuiViewer viewer() {
        return viewer;
    }

    /**
     * @return the lifecycle state
     *
     * @since 0.4.0
     */
    public State state() {
        return state;
    }

    /**
     * Adds a layer on top of the others.
     *
     * @param layer the layer
     *
     * @return this window
     *
     * @since 0.4.0
     */
    public Window<I> addLayer(GuiLayer<I> layer) {
        root.addChild(layer);
        return this;
    }

    /**
     * Removes a layer and disposes it.
     *
     * @param layer the layer
     *
     * @return this window
     *
     * @since 0.4.0
     */
    public Window<I> removeLayer(GuiLayer<I> layer) {
        root.removeChild(layer);
        return this;
    }

    /**
     * Marks the window dirty, so the next {@link #render(long)} returns a frame. Safe from any thread.
     *
     * @since 0.4.0
     */
    public void markDirty() {
        dirty = true;
    }

    /**
     * Calls the listener with each new value of the property, on the render thread at the next tick. The listener
     * ends with the window.
     *
     * @param property the property
     * @param listener the listener, which may change layers
     * @param <T>      the value type
     *
     * @since 0.4.0
     */
    /**
     * Ignores clicks on this window until the returned handle runs, for handlers that finish asynchronously.
     * <p>
     * Holds stack, running a handle more than once does nothing, and the handle is safe to run from any thread.
     *
     * @return the handle releasing this hold
     *
     * @since 0.3.0
     */
    public Runnable hold() {
        holds.incrementAndGet();
        AtomicBoolean released = new AtomicBoolean();
        return () -> {
            if (released.compareAndSet(false, true)) holds.decrementAndGet();
        };
    }

    public <T> void on(GuiProperty<T> property, Consumer<? super T> listener) {
        Consumer<T> queued = value -> {
            pending.add(() -> listener.accept(value));
            dirty = true;
        };
        property.subscribe(queued);
        unsubscribers.add(() -> property.unsubscribe(queued));
    }

    /**
     * Renders the window if it is dirty or a press animation ends on this tick. Runs the queued listeners first.
     *
     * @param tick the current server tick
     *
     * @return the full frame, or null when the window is not dirty or not active
     *
     * @throws IllegalStateException if the window has glyphs but its {@link Gui#text() glyph hook} is not set
     *
     * @since 0.4.0
     */
    public @Nullable Frame<I> render(long tick) {
        if (state != State.ACTIVE) return null;
        runPending();
        if (tick >= renderAt) {
            renderAt = Long.MAX_VALUE;
            dirty = true;
        }
        if (!dirty) return null;
        dirty = false;
        root.refresh();
        Map<GuiSlot, LiveGuiItem<I>> slots = new TreeMap<>(SLOT_ORDER);
        root.collect(slots);
        return frame(slots, tick);
    }

    /**
     * Handles a click. A locked button, or a click inside the cooldown of its viewer, is ignored.
     *
     * @param slot the clicked slot
     * @param type the mouse action
     * @param tick the current server tick
     *
     * @since 0.4.0
     */
    public void click(GuiSlot slot, ClickType type, long tick) {
        if (state != State.ACTIVE || holds.get() > 0) return;
        Map<GuiSlot, LiveGuiItem<I>> slots = new HashMap<>();
        root.collect(slots);
        LiveGuiItem<I> item = slots.get(slot);
        if (item == null || !item.canClick(viewer.uuid(), tick)) return;
        renderAt = Math.min(renderAt, item.click(new ClickContext<>(item, this, slot, type), tick));
        markDirty();
    }

    void suspend() {
        if (state == State.ACTIVE) state = State.SUSPENDED;
    }

    void resume() {
        if (state == State.SUSPENDED) {
            state = State.ACTIVE;
            markDirty();
        }
    }

    void destroy() {
        if (state == State.DESTROYED) return;
        state = State.DESTROYED;
        root.dispose();
        unsubscribers.forEach(Runnable::run);
        unsubscribers.clear();
        pending.clear();
        gui.onClose(this);
    }

    private void runPending() {
        boolean ran = false;
        for (Runnable task = pending.poll(); task != null; task = pending.poll()) {
            task.run();
            ran = true;
        }
        if (ran) dirty = true;
    }

    private Frame<I> frame(Map<GuiSlot, LiveGuiItem<I>> slots, long tick) {
        Map<GuiSlot, I> items = new HashMap<>();
        Map<GuiSlot, List<String>> states = new HashMap<>();
        List<Glyph> glyphs = new ArrayList<>();
        gui.background(this).forEach(component -> glyphs.add(new Glyph(component, Offset.ZERO)));
        slots.forEach((slot, live) -> {
            I item = live.item();
            if (item != null) items.put(slot, item);
            List<String> names = live.states(tick);
            if (!names.isEmpty()) states.put(slot, names);
            List<GuiComponent> components = live.components();
            if (!components.isEmpty()) {
                Offset origin = gui.type().position(slot);
                components.forEach(component -> glyphs.add(new Glyph(component, origin)));
            }
        });
        gui.foreground(this).forEach(component -> glyphs.add(new Glyph(component, Offset.ZERO)));
        Component title = glyphs.isEmpty() ? gui.title(this) : Component.empty().append(compose(glyphs)).append(gui.title(this));
        return new Frame<>(Map.copyOf(items), Map.copyOf(states), title);
    }

    private Component compose(List<Glyph> glyphs) {
        GuiText text = gui.text();
        if (text == null) throw new IllegalStateException("GUI " + gui.key() + " has glyph components but no GuiText hook");
        TextComponent.Builder title = Component.text().color(NamedTextColor.WHITE);
        glyphs.forEach(glyph -> title.append(glyph.component().place(text, glyph.origin())));
        return title.build();
    }

    private record Glyph(GuiComponent component, Offset origin) {}

}
