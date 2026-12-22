/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.StringArgument;

/**
 * Replaces plain Brigadier string types with the vanilla types a Minecraft server can serialize.
 * <p>
 * Since Minecraft 26.4 the server rejects any argument type that is not a {@code SerializableArgument}, so raw
 * {@link StringArgumentType}s fail when the command tree is built. Platforms on Minecraft pass this as the
 * serializer of {@link BrigadierCommandBuilder}. Other platforms keep the Brigadier types, and never load this class.
 *
 * @since 0.1.12
 */
public final class VanillaArgumentTypes {

    private VanillaArgumentTypes() {
    }

    /**
     * @param type the Brigadier argument type of a parameter
     *
     * @return the vanilla equivalent for a {@link StringArgumentType}, or {@code type} unchanged for any other type
     *
     * @since 0.1.12
     */
    public static ArgumentType<?> serializable(ArgumentType<?> type) {
        if (!(type instanceof StringArgumentType string)) return type;
        return switch (string.getType()) {
            case SINGLE_WORD -> StringArgument.word();
            case QUOTABLE_PHRASE -> StringArgument.string();
            case GREEDY_PHRASE -> StringArgument.greedyString();
        };
    }
}
