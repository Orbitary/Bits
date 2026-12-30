/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemSlot;
import xyz.orbitary.bits.module.item.Trigger;
import xyz.orbitary.bits.module.item.Triggers;

import java.util.List;

/**
 * The triggers of Fabric with typed contexts. Each constant has the key and the parents of its neutral counterpart in
 * {@link Triggers}, so a handler written for one of them runs for the same uses.
 *
 * @since 0.4.0
 */
public final class FabricTriggers {

    /**
     * A use by a click of any kind, with a player.
     *
     * @since 0.4.0
     */
    public static final Trigger<ClickContext> CLICK = new Trigger<>(Triggers.CLICK.key(), ClickContext.class, false, List.of());

    /**
     * A left click, in the air or on a block or entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<ClickContext> LEFT_CLICK = new Trigger<>(Triggers.LEFT_CLICK.key(), ClickContext.class, false, List.of(CLICK));

    /**
     * A right click, in the air or on a block or entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<ClickContext> RIGHT_CLICK = new Trigger<>(Triggers.RIGHT_CLICK.key(), ClickContext.class, false, List.of(CLICK));

    /**
     * A click on a block.
     *
     * @since 0.4.0
     */
    public static final Trigger<ClickBlockContext> CLICK_BLOCK = new Trigger<>(Triggers.CLICK_BLOCK.key(), ClickBlockContext.class, false, List.of(CLICK));

    /**
     * A click on an entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<EntityClickContext> CLICK_ENTITY = new Trigger<>(Triggers.CLICK_ENTITY.key(), EntityClickContext.class, false, List.of(CLICK));

    /**
     * A left click on a block.
     *
     * @since 0.4.0
     */
    public static final Trigger<ClickBlockContext> LEFT_CLICK_BLOCK = new Trigger<>(Triggers.LEFT_CLICK_BLOCK.key(), ClickBlockContext.class, false, List.of(CLICK_BLOCK, LEFT_CLICK));

    /**
     * A right click on a block.
     *
     * @since 0.4.0
     */
    public static final Trigger<ClickBlockContext> RIGHT_CLICK_BLOCK = new Trigger<>(Triggers.RIGHT_CLICK_BLOCK.key(), ClickBlockContext.class, false, List.of(CLICK_BLOCK, RIGHT_CLICK));

    /**
     * A left click on an entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<EntityClickContext> LEFT_CLICK_ENTITY = new Trigger<>(Triggers.LEFT_CLICK_ENTITY.key(), EntityClickContext.class, false, List.of(CLICK_ENTITY, LEFT_CLICK));

    /**
     * A right click on an entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<EntityClickContext> RIGHT_CLICK_ENTITY = new Trigger<>(Triggers.RIGHT_CLICK_ENTITY.key(), EntityClickContext.class, false, List.of(CLICK_ENTITY, RIGHT_CLICK));

    /**
     * An attack that the item's holder makes on a living entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<AttackContext> ATTACK = new Trigger<>(Triggers.ATTACK.key(), AttackContext.class, false, List.of());

    static final List<EquipmentSlot> ACTIVE_SLOTS = List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private FabricTriggers() {}

    static ItemSlot slot(InteractionHand hand) {
        return hand == InteractionHand.OFF_HAND ? ItemSlot.OFF_HAND : ItemSlot.MAIN_HAND;
    }

    static ItemSlot slot(EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND -> ItemSlot.MAIN_HAND;
            case OFFHAND -> ItemSlot.OFF_HAND;
            case HEAD -> ItemSlot.HEAD;
            case CHEST -> ItemSlot.CHEST;
            case LEGS -> ItemSlot.LEGS;
            case FEET -> ItemSlot.FEET;
            case BODY -> ItemSlot.BODY;
            default -> ItemSlot.NONE;
        };
    }

    static @Nullable EquipmentSlot equipment(ItemSlot slot) {
        return switch (slot) {
            case MAIN_HAND -> EquipmentSlot.MAINHAND;
            case OFF_HAND -> EquipmentSlot.OFFHAND;
            case HEAD -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case FEET -> EquipmentSlot.FEET;
            case BODY -> EquipmentSlot.BODY;
            case NONE -> null;
        };
    }

    /**
     * What a handler of a click knows about it: the player, the item and the slot.
     *
     * @since 0.4.0
     */
    public interface ClickContext extends ItemContext {

        /**
         * @return the player who clicked
         *
         * @since 0.4.0
         */
        ServerPlayer player();

        /**
         * @return the stack that was used, as it was when the event ran
         *
         * @since 0.4.0
         */
        ItemStack stack();
    }

    /**
     * What a handler of a click on a block knows about it.
     *
     * @since 0.4.0
     */
    public interface ClickBlockContext extends ClickContext {

        /**
         * @return the position of the block that was clicked
         *
         * @since 0.4.0
         */
        BlockPos pos();
    }

    /**
     * What a handler of a click on an entity knows about it.
     *
     * @since 0.4.0
     */
    public interface EntityClickContext extends ClickContext {

        /**
         * @return the entity that was clicked
         *
         * @since 0.4.0
         */
        Entity target();
    }

    /**
     * What a handler of an attack knows about it, and how it can change the damage.
     *
     * @since 0.4.0
     */
    public interface AttackContext extends Triggers.AttackContext {

        /**
         * @return the entity that attacks
         *
         * @since 0.4.0
         */
        LivingEntity attacker();

        /**
         * @return the stack that attacks, as it was when the event ran
         *
         * @since 0.4.0
         */
        ItemStack stack();
    }
}
