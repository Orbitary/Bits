/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;

import java.util.List;

/**
 * The triggers that every platform reports for custom items. Platforms map their own events to these constants.
 *
 * @since 0.4.0
 */
public final class Triggers {

    private Triggers() {}

    /**
     * A use by a click of any kind.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> CLICK = new Trigger<>(Key.key("bits", "click"), ItemContext.class, false, List.of());

    /**
     * A left click, in the air or on a block or entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> LEFT_CLICK = new Trigger<>(Key.key("bits", "left_click"), ItemContext.class, false, List.of(CLICK));

    /**
     * A right click, in the air or on a block or entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> RIGHT_CLICK = new Trigger<>(Key.key("bits", "right_click"), ItemContext.class, false, List.of(CLICK));

    /**
     * A click on a block.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> CLICK_BLOCK = new Trigger<>(Key.key("bits", "click_block"), ItemContext.class, false, List.of(CLICK));

    /**
     * A click on an entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> CLICK_ENTITY = new Trigger<>(Key.key("bits", "click_entity"), ItemContext.class, false, List.of(CLICK));

    /**
     * A left click on a block.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> LEFT_CLICK_BLOCK = new Trigger<>(Key.key("bits", "left_click_block"), ItemContext.class, false, List.of(CLICK_BLOCK, LEFT_CLICK));

    /**
     * A right click on a block.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> RIGHT_CLICK_BLOCK = new Trigger<>(Key.key("bits", "right_click_block"), ItemContext.class, false, List.of(CLICK_BLOCK, RIGHT_CLICK));

    /**
     * A left click on an entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> LEFT_CLICK_ENTITY = new Trigger<>(Key.key("bits", "left_click_entity"), ItemContext.class, false, List.of(CLICK_ENTITY, LEFT_CLICK));

    /**
     * A right click on an entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> RIGHT_CLICK_ENTITY = new Trigger<>(Key.key("bits", "right_click_entity"), ItemContext.class, false, List.of(CLICK_ENTITY, RIGHT_CLICK));

    /**
     * A click on the holder of a worn item.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> CLICKED = new Trigger<>(Key.key("bits", "clicked"), ItemContext.class, false, List.of());

    /**
     * An attack that the item's holder makes on a living entity.
     *
     * @since 0.4.0
     */
    public static final Trigger<AttackContext> ATTACK = new Trigger<>(Key.key("bits", "attack"), AttackContext.class, false, List.of());

    /**
     * A shot with a bow or a crossbow. Vanilla is blocked whenever a handler exists.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> SHOOT = new Trigger<>(Key.key("bits", "shoot"), ItemContext.class, true, List.of());

    /**
     * A use that consumes the item, such as eating or drinking.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> CONSUME = new Trigger<>(Key.key("bits", "consume"), ItemContext.class, false, List.of());

    /**
     * A drop of the item. Vanilla is blocked whenever a handler exists.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> DROP = new Trigger<>(Key.key("bits", "drop"), ItemContext.class, true, List.of());

    /**
     * A change of the item in an equipment slot.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> EQUIPMENT = new Trigger<>(Key.key("bits", "equipment"), ItemContext.class, false, List.of());

    /**
     * The item enters the main or off hand.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> HOLD = new Trigger<>(Key.key("bits", "hold"), ItemContext.class, false, List.of(EQUIPMENT));

    /**
     * The item leaves the main or off hand.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> RELEASE = new Trigger<>(Key.key("bits", "release"), ItemContext.class, false, List.of(EQUIPMENT));

    /**
     * The item enters an armour slot.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> WEAR = new Trigger<>(Key.key("bits", "wear"), ItemContext.class, false, List.of(EQUIPMENT));

    /**
     * The item leaves an armour slot.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> UNWEAR = new Trigger<>(Key.key("bits", "unwear"), ItemContext.class, false, List.of(EQUIPMENT));

    /**
     * A fishing event of a fishing rod.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> FISH = new Trigger<>(Key.key("bits", "fish"), ItemContext.class, false, List.of());

    /**
     * The line of a fishing rod is cast.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> CAST = new Trigger<>(Key.key("bits", "cast"), ItemContext.class, false, List.of(FISH));

    /**
     * The line of a fishing rod is reeled in.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> REEL_IN = new Trigger<>(Key.key("bits", "reel_in"), ItemContext.class, false, List.of(FISH));

    /**
     * The holder starts to crouch.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> CROUCH = new Trigger<>(Key.key("bits", "crouch"), ItemContext.class, false, List.of());

    /**
     * The holder starts to sneak, which is a crouch.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> SNEAK = new Trigger<>(Key.key("bits", "sneak"), ItemContext.class, false, List.of(CROUCH));

    /**
     * The holder stops crouching.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> UNSNEAK = new Trigger<>(Key.key("bits", "unsneak"), ItemContext.class, false, List.of(CROUCH));

    /**
     * The holder jumps.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> JUMP = new Trigger<>(Key.key("bits", "jump"), ItemContext.class, false, List.of());

    /**
     * A totem of undying protects the holder from death.
     *
     * @since 0.4.0
     */
    public static final Trigger<ItemContext> TOTEM = new Trigger<>(Key.key("bits", "totem"), ItemContext.class, false, List.of());

    /**
     * What a handler of {@link #ATTACK} knows about the attack, and how it can change the damage.
     *
     * @since 0.4.0
     */
    public interface AttackContext extends ItemContext {

        /**
         * Sets the damage that the attack deals.
         *
         * @param amount the damage, at least zero
         *
         * @since 0.4.0
         */
        void damage(double amount);
    }
}
