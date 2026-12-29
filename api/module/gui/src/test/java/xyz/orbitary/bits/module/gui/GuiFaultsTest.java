/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;
import xyz.orbitary.bits.util.component.Offset;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class GuiFaultsTest {

    private static final GuiType CHEST = GuiType.chest(3);
    private static final GuiSlot FIRST = GuiSlot.of(0);
    private static final GuiText TEXT = new GuiText() {
        @Override
        public int width(Component component) {
            return 6;
        }

        @Override
        public Component offsetY(Component component, int y) {
            return component;
        }
    };

    private static final class Viewer implements GuiViewer {
        private final UUID uuid = UUID.randomUUID();

        @Override
        public UUID uuid() {
            return uuid;
        }

        @Override
        public Locale locale() {
            return Locale.ROOT;
        }

        @Override
        public <P> P as(Class<P> type) {
            return type.cast(this);
        }
    }

    private static Gui<String> gui(GuiText text, Supplier<Component> title) {
        return new Gui<>(Key.key("bits", "test"), CHEST) {
            @Override
            protected GuiText text() {
                return text;
            }

            @Override
            protected Component title(Window<String> window) {
                return title.get();
            }
        };
    }

    private static Frame<String> frame(Window<String> window, long tick) {
        Frame<String> frame = window.render(tick);
        assertNotNull(frame);
        return frame;
    }

    private static GuiItem<String> glyphItem(String name) {
        return GuiItem.basic(name).component(List.of(new GuiComponent(Component.text(name), Offset.ZERO))).build();
    }

    @Test
    void lockedButtonsAndCooldownsDoNotStopClicks() {
        Window<String> window = gui(TEXT, Component::empty).buildWindow(new Viewer());
        AtomicInteger lockedClicks = new AtomicInteger();
        AtomicInteger cooledClicks = new AtomicInteger();
        window.addLayer(GuiLayer.<String>empty()
          .setItem(GuiSlot.of(0), GuiItem.button("locked").locked(() -> true).onClick(_ -> lockedClicks.incrementAndGet()).build())
          .setItem(GuiSlot.of(1), GuiItem.button("cooled").onClick(_ -> cooledClicks.incrementAndGet()).build()));

        window.click(GuiSlot.of(0), ClickType.LEFT, 5);
        assertEquals(0, lockedClicks.get());

        window.click(GuiSlot.of(1), ClickType.LEFT, 5);
        window.click(GuiSlot.of(1), ClickType.LEFT, 5);
        assertEquals(1, cooledClicks.get());

        window.click(GuiSlot.of(1), ClickType.LEFT, 6);
        assertEquals(2, cooledClicks.get());
    }

    @Test
    void aRemovedGlyphStaysInTheTitle() {
        AtomicReference<List<GuiComponent>> glyphs = new AtomicReference<>(List.of(new GuiComponent(Component.text("G"), Offset.ZERO)));
        Window<String> window = gui(TEXT, Component::empty).buildWindow(new Viewer());
        window.addLayer(GuiLayer.<String>empty().setItem(FIRST, GuiItem.basic("item").component(glyphs::get).build()));
        assertNotEquals(Component.empty(), frame(window, 0).title());

        glyphs.set(List.of());
        window.markDirty();
        assertEquals(Component.empty(), frame(window, 1).title());
    }

    @Test
    void theGlyphsAreFollowedByThePlainTitle() {
        Window<String> window = gui(TEXT, () -> Component.text("plain")).buildWindow(new Viewer());
        window.addLayer(GuiLayer.<String>empty().setItem(FIRST, glyphItem("G")));
        assertEquals(Component.text("plain"), frame(window, 0).title().children().getLast());
    }

    @Test
    void goingBackShowsTheFirstTitle() {
        GuiProperty<String> name = GuiProperty.of("first");
        Gui<String> gui = new Gui<>(Key.key("bits", "test"), CHEST) {
            @Override
            protected Component title(Window<String> window) {
                return Component.text(name.get());
            }
        };
        WindowStack<String> stack = new WindowStack<>();
        Window<String> first = gui.buildWindow(new Viewer());
        stack.push(first);
        assertEquals(Component.text("first"), frame(first, 0).title());

        stack.push(gui.buildWindow(new Viewer()));
        name.set("second");
        stack.back();

        assertEquals(Component.text("second"), frame(first, 1).title());
    }

    @Test
    void anItemThatBecomesNullStaysInTheSlot() {
        AtomicReference<String> value = new AtomicReference<>("item");
        Window<String> window = gui(TEXT, Component::empty).buildWindow(new Viewer());
        window.addLayer(GuiLayer.<String>empty().setItem(FIRST, GuiItem.basic(() -> value.get()).build()));
        assertEquals("item", frame(window, 0).items().get(FIRST));

        value.set(null);
        window.markDirty();
        assertFalse(frame(window, 1).items().containsKey(FIRST));
    }

    @Test
    void propertyListenersEndWithTheWindow() {
        GuiProperty<Integer> property = GuiProperty.of(0);
        AtomicInteger calls = new AtomicInteger();
        Window<String> window = gui(TEXT, Component::empty).buildWindow(new Viewer());
        window.on(property, _ -> calls.incrementAndGet());
        window.addLayer(GuiLayer.<String>empty().depend(property));

        property.set(1);
        frame(window, 0);
        assertEquals(1, calls.get());

        window.destroy();
        property.set(2);
        assertEquals(1, calls.get());
        assertNull(window.render(1));
    }

    @Test
    void setLaterChangesLayersFromAnotherThread() throws InterruptedException {
        GuiProperty<String> label = GuiProperty.of("before");
        GuiLayer<String> layer = GuiLayer.empty();
        AtomicReference<Thread> changedBy = new AtomicReference<>();
        Window<String> window = gui(TEXT, Component::empty).buildWindow(new Viewer());
        window.addLayer(layer);
        window.on(label, value -> {
            changedBy.set(Thread.currentThread());
            layer.setItem(FIRST, GuiItem.basic(value).build());
        });

        Thread setter = new Thread(() -> label.set("after"));
        setter.start();
        setter.join();
        assertNull(changedBy.get());

        Frame<String> frame = frame(window, 0);
        assertSame(Thread.currentThread(), changedBy.get());
        assertEquals("after", frame.items().get(FIRST));
    }

    @Test
    void oneLiveItemInTwoLayersThrows() {
        Window<String> window = gui(TEXT, Component::empty).buildWindow(new Viewer());
        LiveGuiItem<String> shared = GuiItem.basic("shared").build().createInstance();
        window.addLayer(GuiLayer.<String>empty().setLiveItem(FIRST, shared));
        window.addLayer(GuiLayer.<String>empty().setLiveItem(GuiSlot.of(1), shared));

        Frame<String> frame = assertDoesNotThrow(() -> frame(window, 0));
        assertEquals(Map.of(FIRST, "shared", GuiSlot.of(1), "shared"), frame.items());
    }

    @Test
    void pageDoesNotRefreshOrStayInRange() {
        List<LiveGuiItem<String>> content = new ArrayList<>();
        for (int i = 0; i < 10; i++) content.add(GuiItem.basic("i" + i).build().createInstance());
        GuiProperty<Integer> page = GuiProperty.of(99);
        Window<String> window = gui(TEXT, Component::empty).buildWindow(new Viewer());
        window.addLayer(GuiLayers.pagination(() -> content)
          .slots(GuiSlot.of(0), GuiSlot.of(1), GuiSlot.of(2), GuiSlot.of(3))
          .page(page)
          .build());

        assertEquals(Map.of(GuiSlot.of(0), "i8", GuiSlot.of(1), "i9"), frame(window, 0).items());

        content.add(GuiItem.basic("i10").build().createInstance());
        content.add(GuiItem.basic("i11").build().createInstance());
        window.markDirty();
        assertEquals(Map.of(GuiSlot.of(0), "i8", GuiSlot.of(1), "i9", GuiSlot.of(2), "i10", GuiSlot.of(3), "i11"), frame(window, 1).items());
    }

    @Test
    void glyphDrawOrderChangesBetweenRestarts() {
        Gui<String> gui = gui(TEXT, Component::empty);
        Window<String> first = gui.buildWindow(new Viewer());
        first.addLayer(GuiLayer.<String>empty()
          .setItem(GuiSlot.of(5), glyphItem("five"))
          .setItem(GuiSlot.of(1), glyphItem("one")));
        Window<String> restarted = gui.buildWindow(new Viewer());
        restarted.addLayer(GuiLayer.<String>empty()
          .setItem(GuiSlot.of(1), glyphItem("one"))
          .setItem(GuiSlot.of(5), glyphItem("five")));

        Component title = frame(first, 0).title();
        assertNotEquals(Component.empty(), title);
        assertEquals(title, frame(restarted, 0).title());
    }

    @Test
    void heldWindowIgnoresClicksUntilReleased() {
        AtomicInteger clicks = new AtomicInteger();
        Window<String> window = gui(TEXT, Component::empty).buildWindow(new Viewer());
        window.addLayer(GuiLayers.filled(GuiItem.basic("a").cooldown(0).onClick(_ -> clicks.incrementAndGet()).build()).slots(FIRST).build());

        Runnable release = window.hold();
        window.click(FIRST, ClickType.LEFT, 1);
        assertEquals(0, clicks.get());

        release.run();
        release.run();
        window.click(FIRST, ClickType.LEFT, 2);
        assertEquals(1, clicks.get());
    }
}
