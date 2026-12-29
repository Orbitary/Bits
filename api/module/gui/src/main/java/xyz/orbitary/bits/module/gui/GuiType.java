/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import xyz.orbitary.bits.util.component.Offset;

import java.util.List;
import java.util.stream.IntStream;

/**
 * The shape of a menu: a chest with 1 to 6 rows, or a hopper with 5 slots.
 * <p>
 * Positions are the top left corner of a slot, measured from the text origin of the title. The origin is
 * 14 pixels above the top of a chest's slots, and 8 pixels left of its first column, so
 * {@link #position(GuiSlot)} matches the vanilla layout after that shift.
 *
 * @since 0.4.0
 */
public final class GuiType {
    private static final int BOX_SIZE = 18;
    private static final int HOPPER_SIZE = 5;
    private static final int HOPPER_HEIGHT = 37;
    private static final int CHEST_HEIGHT_PADDING = 16;
    private static final int PLAYER_ROW_SIZE = 9;
    private static final int PLAYER_SIZE = 36;
    private static final int HOTBAR_OFFSET = 58;
    private static final int MENU_TOP = 4;
    private static final int HOPPER_LEFT = 36;

    private final int rows;

    private GuiType(int rows) {
        this.rows = rows;
    }

    /**
     * Creates a chest with the given number of rows.
     *
     * @param rows the number of rows, from 1 to 6
     *
     * @return the chest type
     *
     * @throws IllegalArgumentException if the rows are outside 1 to 6
     *
     * @since 0.4.0
     */
    public static GuiType chest(int rows) {
        if (rows < 1 || rows > 6) throw new IllegalArgumentException("Chest rows must be between 1 and 6: " + rows);
        return new GuiType(rows);
    }

    /**
     * @return the hopper type, which has five slots
     *
     * @since 0.4.0
     */
    public static GuiType hopper() {
        return new GuiType(0);
    }

    /**
     * @return whether this is a hopper
     *
     * @since 0.4.0
     */
    public boolean isHopper() {
        return rows == 0;
    }

    /**
     * @return the number of chest rows, or 0 for a hopper
     *
     * @since 0.4.0
     */
    public int rows() {
        return rows;
    }

    /**
     * @return the number of menu slots
     *
     * @since 0.4.0
     */
    public int size() {
        return isHopper() ? HOPPER_SIZE : rows * PLAYER_ROW_SIZE;
    }

    /**
     * @return every menu slot in index order
     *
     * @since 0.4.0
     */
    public List<GuiSlot> slots() {
        return IntStream.range(0, size()).mapToObj(index -> GuiSlot.of(index)).toList();
    }

    /**
     * Returns the top left corner of a slot, measured from the title's text origin.
     *
     * @param slot the slot
     *
     * @return the position in pixels
     *
     * @throws IllegalArgumentException if a menu or player index is outside the window
     *
     * @since 0.4.0
     */
    public Offset position(GuiSlot slot) {
        return switch (slot.type()) {
            case MENU -> menuPosition(slot.index());
            case PLAYER -> playerPosition(slot.index());
        };
    }

    private Offset menuPosition(int index) {
        if (index >= size()) throw new IllegalArgumentException("Menu slot " + index + " is outside a window of " + size() + " slots");
        if (isHopper()) return Offset.of(HOPPER_LEFT + index * BOX_SIZE, MENU_TOP);
        return Offset.of(index % PLAYER_ROW_SIZE * BOX_SIZE, MENU_TOP + index / PLAYER_ROW_SIZE * BOX_SIZE);
    }

    private Offset playerPosition(int index) {
        if (index >= PLAYER_SIZE) throw new IllegalArgumentException("Player slot " + index + " is outside the inventory");
        int row = index / PLAYER_ROW_SIZE;
        int column = index % PLAYER_ROW_SIZE * BOX_SIZE;
        int height = height();
        if (row == 0) return Offset.of(column, HOTBAR_OFFSET + height);
        return Offset.of(column, (row - 1) * BOX_SIZE + height);
    }

    private int height() {
        return isHopper() ? HOPPER_HEIGHT : rows * BOX_SIZE + CHEST_HEIGHT_PADDING;
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof GuiType other && other.rows == rows);
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(rows);
    }

}
