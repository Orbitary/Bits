/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import java.util.UUID;

interface ItemState {

    void clear(UUID player);

    void clearAll();
}
