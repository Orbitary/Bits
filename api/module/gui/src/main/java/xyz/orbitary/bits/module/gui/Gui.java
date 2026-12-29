/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * The definition of a GUI. Subclasses override the hooks. A window is made from it with {@link #buildWindow(GuiViewer)}.
 *
 * @param <I> the platform item type
 *
 * @since 0.4.0
 */
public abstract class Gui<I> {
    private final Key key;
    private final GuiType type;

    /**
     * @param key  the id of this GUI
     * @param type the shape of the menu
     *
     * @since 0.4.0
     */
    protected Gui(Key key, GuiType type) {
        this.key = Objects.requireNonNull(key, "key");
        this.type = Objects.requireNonNull(type, "type");
    }

    /**
     * @return the id of this GUI
     *
     * @since 0.4.0
     */
    public final Key key() {
        return key;
    }

    /**
     * @return the shape of the menu
     *
     * @since 0.4.0
     */
    public final GuiType type() {
        return type;
    }

    /**
     * Creates a window of this GUI for the viewer and runs {@link #postProcessWindow(Window)} on it.
     *
     * @param viewer the viewer
     *
     * @return the new window, which is active and dirty
     *
     * @since 0.4.0
     */
    public final Window<I> buildWindow(GuiViewer viewer) {
        Window<I> window = new Window<>(this, viewer);
        postProcessWindow(window);
        return window;
    }

    /**
     * The optional glyph hook. Without one, a GUI with glyphs throws when it renders.
     *
     * @return the hook, or null for none
     *
     * @since 0.4.0
     */
    protected @Nullable GuiText text() {
        return null;
    }

    /**
     * The plain title, used when the window has no glyphs.
     *
     * @param window the window
     *
     * @return the title
     *
     * @since 0.4.0
     */
    protected Component title(Window<I> window) {
        return Component.empty();
    }

    /**
     * The glyphs under everything else in the title.
     *
     * @param window the window
     *
     * @return the glyphs, bottom first
     *
     * @since 0.4.0
     */
    protected List<GuiComponent> background(Window<I> window) {
        return List.of();
    }

    /**
     * The glyphs over everything else in the title.
     *
     * @param window the window
     *
     * @return the glyphs, bottom first
     *
     * @since 0.4.0
     */
    protected List<GuiComponent> foreground(Window<I> window) {
        return List.of();
    }

    /**
     * Adds layers or other setup to a new window.
     *
     * @param window the new window
     *
     * @since 0.4.0
     */
    protected void postProcessWindow(Window<I> window) {}

    /**
     * Runs when the window closes, after its listeners end.
     *
     * @param window the closing window
     *
     * @since 0.4.0
     */
    protected void onClose(Window<I> window) {}

}
