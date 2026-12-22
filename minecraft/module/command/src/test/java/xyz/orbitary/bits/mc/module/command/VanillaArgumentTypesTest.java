/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.SerializableArgument;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VanillaArgumentTypesTest {

    @Test
    void stringTypesBecomeSerializable() {
        assertTrue(VanillaArgumentTypes.serializable(StringArgumentType.word()) instanceof SerializableArgument.BrigadierWrapper<?>);
        assertTrue(VanillaArgumentTypes.serializable(StringArgumentType.string()) instanceof SerializableArgument.BrigadierWrapper<?>);
        assertTrue(VanillaArgumentTypes.serializable(StringArgumentType.greedyString()) instanceof SerializableArgument.BrigadierWrapper<?>);
    }

    @Test
    void otherTypesPassThrough() {
        ArgumentType<Integer> integer = IntegerArgumentType.integer();
        assertSame(integer, VanillaArgumentTypes.serializable(integer));
    }
}
