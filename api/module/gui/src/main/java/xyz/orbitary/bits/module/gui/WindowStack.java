/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * The windows open for one viewer. Only the top window is active. Pushing suspends the one below, and going back
 * resumes it with a dirty flag, so it shows its current title.
 *
 * @param <I> the platform item type
 *
 * @since 0.4.0
 */
public final class WindowStack<I> {
    private final Deque<Window<I>> windows = new ArrayDeque<>();

    /**
     * Opens a window on top of the stack.
     *
     * @param window the window
     *
     * @since 0.4.0
     */
    public void push(Window<I> window) {
        Optional<Window<I>> current = top();
        current.ifPresent(Window::suspend);
        windows.push(window);
    }

    /**
     * @return the active window, if any
     *
     * @since 0.4.0
     */
    public Optional<Window<I>> top() {
        return Optional.ofNullable(windows.peek());
    }

    /**
     * Closes the top window and resumes the one below it.
     *
     * @return the window that is now on top, if any
     *
     * @since 0.4.0
     */
    public Optional<Window<I>> back() {
        Optional.ofNullable(windows.poll()).ifPresent(Window::destroy);
        Optional<Window<I>> previous = top();
        previous.ifPresent(Window::resume);
        return previous;
    }

    /**
     * Closes every window, top first.
     *
     * @since 0.4.0
     */
    public void closeAll() {
        while (!windows.isEmpty()) windows.pop().destroy();
    }

    /**
     * @return whether no window is open
     *
     * @since 0.4.0
     */
    public boolean isEmpty() {
        return windows.isEmpty();
    }

}
