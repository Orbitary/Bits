/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.command;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import xyz.orbitary.bits.module.command.Condition;


/**
 * Conditions for Fabric commands. Use them with {@link xyz.orbitary.bits.module.command.Guard}.
 *
 * @since 0.1.13
 */
public final class FabricConditions {

    private FabricConditions() {}

    /**
     * Passes only when the source is a player.
     *
     * @since 0.1.13
     */
    public static final class PlayerSender implements Condition<CommandSourceStack> {
        @Override
        public boolean test(CommandSourceStack source) {
            return source.getPlayer() != null;
        }

        @Override
        public String failureMessage() {
            return "Run this as a player.";
        }
    }

    /**
     * Passes only when the source is not a player, such as the console or a command block.
     *
     * @since 0.1.13
     */
    public static final class NonPlayerSender implements Condition<CommandSourceStack> {
        @Override
        public boolean test(CommandSourceStack source) {
            return source.getPlayer() == null;
        }

        @Override
        public String failureMessage() {
            return "Run this from the console.";
        }
    }

    /**
     * Passes only when the source is a player in the given game mode.
     *
     * @since 0.1.13
     */
    public abstract static class PlayerGameType implements Condition<CommandSourceStack> {

        private final GameType gameType;

        protected PlayerGameType(GameType gameType) {
            this.gameType = gameType;
        }

        @Override
        public boolean test(CommandSourceStack source) {
            ServerPlayer player = source.getPlayer();
            return player != null && player.gameMode() == gameType;
        }

    }

    /**
     * @since 0.1.13
     */
    public static final class Creative extends PlayerGameType {
        public Creative() {
            super(GameType.CREATIVE);
        }
    }

    /**
     * @since 0.1.13
     */
    public static final class Survival extends PlayerGameType {
        public Survival() {
            super(GameType.SURVIVAL);
        }
    }

    /**
     * @since 0.1.13
     */
    public static final class Adventure extends PlayerGameType {
        public Adventure() {
            super(GameType.ADVENTURE);
        }
    }

    /**
     * @since 0.1.13
     */
    public static final class Spectator extends PlayerGameType {
        public Spectator() {
            super(GameType.SPECTATOR);
        }
    }

}
