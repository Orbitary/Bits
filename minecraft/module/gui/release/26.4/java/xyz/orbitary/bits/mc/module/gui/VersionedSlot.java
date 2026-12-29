/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.gui;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import xyz.orbitary.bits.module.gui.GuiSlot;
import xyz.orbitary.bits.module.gui.SlotType;

final class VersionedSlot extends Slot {

    VersionedSlot(Container container, int slot, int x, int y, GuiSlot role) {
        super(container, slot, x, y, section(role));
    }

    private static Slot.Section section(GuiSlot role) {
        if (role.type() == SlotType.MENU) return Slot.Section.CONTAINER;
        return role.index() < 9 ? Slot.Section.HOTBAR : Slot.Section.INVENTORY;
    }

}
