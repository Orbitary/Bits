/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemSlot;
import xyz.orbitary.bits.module.item.Trigger;
import xyz.orbitary.bits.module.item.Triggers;

import java.util.List;
import java.util.Set;

/**
 * The triggers of Paper with typed contexts. Each constant has the key and the parents of its neutral counterpart in
 * {@link Triggers}, so a handler written for one of them runs for the same uses.
 *
 * @since 0.4.0
 */
public final class PaperTriggers {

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

    static final Set<EquipmentSlot> ACTIVE_SLOTS = Set.of(EquipmentSlot.HAND, EquipmentSlot.OFF_HAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private PaperTriggers() {}

    static ItemSlot slot(@Nullable EquipmentSlot slot) {
        if (slot == null) return ItemSlot.NONE;
        return switch (slot) {
            case HAND -> ItemSlot.MAIN_HAND;
            case OFF_HAND -> ItemSlot.OFF_HAND;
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
            case MAIN_HAND -> EquipmentSlot.HAND;
            case OFF_HAND -> EquipmentSlot.OFF_HAND;
            case HEAD -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case FEET -> EquipmentSlot.FEET;
            case BODY -> EquipmentSlot.BODY;
            case NONE -> null;
        };
    }

    static Trigger<ItemContext> fish(PlayerFishEvent.State state) {
        return switch (state) {
            case FISHING -> Triggers.CAST;
            case CAUGHT_ENTITY, REEL_IN -> Triggers.REEL_IN;
            default -> Triggers.FISH;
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
        Player player();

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
         * @return the block that was clicked
         *
         * @since 0.4.0
         */
        Block block();
    }

    /**
     * What a handler of a click on an entity knows about it.
     *
     * @since 0.4.0
     */
    public interface EntityClickContext extends ClickContext {

        /**
         * @return the entity that was clicked, which may exist only in packets when a consumer provides it
         *
         * @since 0.4.0
         */
        Object target();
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
