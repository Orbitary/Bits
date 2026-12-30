/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import xyz.orbitary.bits.module.item.CustomItem;

/**
 * A custom item on a Fabric server. Subclasses describe the item's stack, values and behaviour in {@link #define}.
 *
 * @since 0.4.0
 */
public abstract class FabricItem extends CustomItem<FabricItemDefinition> {}
