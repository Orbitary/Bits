/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.gui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class GuiInferenceTest {

    @Test
    void factoriesInferTheItemTypeWithoutAnExplicitArgument() {
        GuiItem<String> button = GuiItem.button("stack").duration(3).locked(() -> false).onClick(_ -> {}).build();
        GuiItem<String> supplied = GuiItem.button(() -> "stack").build();
        GuiLayer<String> filled = GuiLayers.filled(button).slots(GuiSlot.of(0)).build();
        GuiLayer<String> paged = GuiLayers.pagination(List.of(supplied.createInstance()))
          .slots(GuiSlot.of(1))
          .arrow(GuiLayers.PaginationDirection.LEFT, "arrow", GuiSlot.of(2))
          .build();
        GuiLayer<String> random = GuiLayers.randomlyDistributed(List.of(GuiItem.basic(() -> "basic").build().createInstance()))
          .possibleSlots(GuiSlot.of(3))
          .count(1)
          .build();

        assertNotNull(filled);
        assertNotNull(paged);
        assertNotNull(random);
    }

}
