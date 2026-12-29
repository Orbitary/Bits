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

final class VersionedSlot extends Slot {

    VersionedSlot(Container container, int slot, int x, int y, GuiSlot role) {
        super(container, slot, x, y);
    }

}
