/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemSlot;
import xyz.orbitary.bits.module.item.ItemValues;

import java.time.Duration;
import java.util.UUID;

/**
 * The contexts that Fabric hands to handlers. A handler of a trigger receives one of them, typed by the trigger.
 *
 * @since 0.4.0
 */
public final class FabricContexts {

    private FabricContexts() {}

    /**
     * One use of a custom item by an entity, in one slot.
     *
     * @since 0.4.0
     */
    public static class Use implements ItemContext {

        private final FabricItems items;
        private final CustomItem<FabricItemDefinition> item;
        private final LivingEntity entity;
        private final ItemSlot slot;
        private final ItemStack stack;

        Use(FabricItems items, CustomItem<FabricItemDefinition> item, LivingEntity entity, ItemSlot slot, ItemStack stack) {
            this.items = items;
            this.item = item;
            this.entity = entity;
            this.slot = slot;
            this.stack = stack;
        }

        /**
         * @param items  the items of the server
         * @param item   the item that is used
         * @param entity the entity that holds the item
         * @param slot   the slot where the item is held or worn
         * @param stack  the stack that was used, as it was when the event ran
         *
         * @return the context of the use
         *
         * @since 0.4.0
         */
        public static Use of(FabricItems items, CustomItem<FabricItemDefinition> item, LivingEntity entity, ItemSlot slot, ItemStack stack) {
            return new Use(items, item, entity, slot, stack);
        }

        /**
         * @return the entity that holds the item
         *
         * @since 0.4.0
         */
        public LivingEntity entity() {
            return entity;
        }

        /**
         * @return the stack that was used, as it was when the event ran
         *
         * @since 0.4.0
         */
        public ItemStack stack() {
            return stack;
        }

        /**
         * @return the item that was used
         *
         * @since 0.4.0
         */
        @Override
        public CustomItem<?> item() {
            return item;
        }

        /**
         * @return the slot where the item is held or worn
         *
         * @since 0.4.0
         */
        @Override
        public ItemSlot slot() {
            return slot;
        }

        /**
         * @return the ID of the entity that holds the item
         *
         * @since 0.4.0
         */
        @Override
        public UUID holder() {
            return entity.getUUID();
        }

        /**
         * @return whether the cooldown of the stack's group is busy, for a player holder only
         *
         * @since 0.4.0
         */
        @Override
        public boolean onCooldown() {
            return entity instanceof ServerPlayer player && items.onCooldown(player, stack);
        }

        /**
         * @param duration the length of the cooldown, or {@code null} for the item's own cooldown
         *
         * @since 0.4.0
         */
        @Override
        public void startCooldown(@Nullable Duration duration) {
            if (!(entity instanceof ServerPlayer player)) return;
            Duration length = duration == null ? items.value(stack, ItemValues.COOLDOWN) : duration;
            items.reserveCooldown(player, stack, (int) (length.toMillis() / 50));
        }

        /**
         * @param amount the number of items to take
         *
         * @return whether the held stack of the item has at least this many
         *
         * @since 0.4.0
         */
        @Override
        public boolean canConsume(int amount) {
            @Nullable ItemStack held = held();
            return held != null && held.getCount() >= amount;
        }

        /**
         * @param amount the number of items to take
         *
         * @since 0.4.0
         */
        @Override
        public void consume(int amount) {
            @Nullable ItemStack held = held();
            @Nullable EquipmentSlot equipment = FabricTriggers.equipment(slot);
            if (held == null || equipment == null || held.getCount() < amount) return;
            held.shrink(amount);
            entity.setItemSlot(equipment, held);
        }

        private @Nullable ItemStack held() {
            @Nullable EquipmentSlot equipment = FabricTriggers.equipment(slot);
            if (equipment == null) return null;
            ItemStack held = entity.getItemBySlot(equipment);
            return !held.isEmpty() && items.item(held).orElse(null) == item ? held : null;
        }
    }

    /**
     * A direct attack that a player makes with a custom item.
     *
     * @since 0.4.0
     */
    public static final class Attack extends Use implements FabricTriggers.AttackContext {

        private double damage;

        private Attack(FabricItems items, CustomItem<FabricItemDefinition> item, LivingEntity entity, ItemStack stack, double damage) {
            super(items, item, entity, ItemSlot.MAIN_HAND, stack);
            this.damage = damage;
        }

        /**
         * @param items  the items of the server
         * @param item   the item that attacks
         * @param entity the entity that attacks
         * @param stack  the stack that attacks, as it was when the attack started
         * @param damage the damage that the attack deals before any handler changes it
         *
         * @return the context of the attack
         *
         * @since 0.4.0
         */
        public static Attack of(FabricItems items, CustomItem<FabricItemDefinition> item, LivingEntity entity, ItemStack stack, double damage) {
            return new Attack(items, item, entity, stack, damage);
        }

        /**
         * @return the entity that attacks
         *
         * @since 0.4.0
         */
        @Override
        public LivingEntity attacker() {
            return entity();
        }

        /**
         * @return the damage that the attack deals, after the handlers that ran so far
         *
         * @since 0.4.0
         */
        public double damage() {
            return damage;
        }

        /**
         * @param amount the damage that the attack deals
         *
         * @since 0.4.0
         */
        @Override
        public void damage(double amount) {
            damage = amount;
        }
    }

    /**
     * A click by a player with a custom item, in the air or on an entity.
     *
     * @since 0.4.0
     */
    public static class Click extends Use implements FabricTriggers.ClickContext {

        private final ServerPlayer player;

        Click(FabricItems items, CustomItem<FabricItemDefinition> item, ServerPlayer player, ItemSlot slot, ItemStack stack) {
            super(items, item, player, slot, stack);
            this.player = player;
        }

        /**
         * @param items  the items of the server
         * @param item   the item that is clicked
         * @param player the player who clicks
         * @param slot   the slot where the item is held
         * @param stack  the stack that was used, as it was when the event ran
         *
         * @return the context of the click
         *
         * @since 0.4.0
         */
        public static Click of(FabricItems items, CustomItem<FabricItemDefinition> item, ServerPlayer player, ItemSlot slot, ItemStack stack) {
            return new Click(items, item, player, slot, stack);
        }

        /**
         * @return the player who clicked
         *
         * @since 0.4.0
         */
        @Override
        public ServerPlayer player() {
            return player;
        }
    }

    /**
     * A click by a player with a custom item on a block.
     *
     * @since 0.4.0
     */
    public static final class ClickBlock extends Click implements FabricTriggers.ClickBlockContext {

        private final BlockPos pos;

        private ClickBlock(FabricItems items, CustomItem<FabricItemDefinition> item, ServerPlayer player, ItemSlot slot, ItemStack stack, BlockPos pos) {
            super(items, item, player, slot, stack);
            this.pos = pos;
        }

        /**
         * @param items  the items of the server
         * @param item   the item that is clicked
         * @param player the player who clicks
         * @param slot   the slot where the item is held
         * @param stack  the stack that was used, as it was when the event ran
         * @param pos    the position of the block that was clicked
         *
         * @return the context of the click
         *
         * @since 0.4.0
         */
        public static ClickBlock of(FabricItems items, CustomItem<FabricItemDefinition> item, ServerPlayer player, ItemSlot slot, ItemStack stack, BlockPos pos) {
            return new ClickBlock(items, item, player, slot, stack, pos);
        }

        /**
         * @return the position of the block that was clicked
         *
         * @since 0.4.0
         */
        @Override
        public BlockPos pos() {
            return pos;
        }
    }

    /**
     * A click by a player with a custom item on an entity.
     *
     * @since 0.4.0
     */
    public static final class EntityClick extends Click implements FabricTriggers.EntityClickContext {

        private final Entity target;

        private EntityClick(FabricItems items, CustomItem<FabricItemDefinition> item, ServerPlayer player, ItemSlot slot, ItemStack stack, Entity target) {
            super(items, item, player, slot, stack);
            this.target = target;
        }

        /**
         * @param items  the items of the server
         * @param item   the item that is clicked
         * @param player the player who clicks
         * @param slot   the slot where the item is held
         * @param stack  the stack that was used, as it was when the event ran
         * @param target the entity that was clicked
         *
         * @return the context of the click
         *
         * @since 0.4.0
         */
        public static EntityClick of(FabricItems items, CustomItem<FabricItemDefinition> item, ServerPlayer player, ItemSlot slot, ItemStack stack, Entity target) {
            return new EntityClick(items, item, player, slot, stack, target);
        }

        /**
         * @return the entity that was clicked
         *
         * @since 0.4.0
         */
        @Override
        public Entity target() {
            return target;
        }
    }

    /**
     * A use that consumes the item, such as eating. Consumption is taken after the vanilla use, so it is only counted here.
     *
     * @since 0.4.0
     */
    public static final class Consume extends Use {

        private int consumed;

        private Consume(FabricItems items, CustomItem<FabricItemDefinition> item, LivingEntity entity, ItemSlot slot, ItemStack stack) {
            super(items, item, entity, slot, stack);
        }

        /**
         * @param items  the items of the server
         * @param item   the item that is consumed
         * @param entity the entity that consumes the item
         * @param slot   the slot where the item is held
         * @param stack  the stack that is consumed, as it was when the event ran
         *
         * @return the context of the consumption
         *
         * @since 0.4.0
         */
        public static Consume of(FabricItems items, CustomItem<FabricItemDefinition> item, LivingEntity entity, ItemSlot slot, ItemStack stack) {
            return new Consume(items, item, entity, slot, stack);
        }

        /**
         * @param amount the number of items to take, added to the ones taken before
         *
         * @since 0.4.0
         */
        @Override
        public void consume(int amount) {
            consumed += amount;
        }

        /**
         * @return the number of items that the handlers asked to take
         *
         * @since 0.4.0
         */
        public int consumed() {
            return consumed;
        }
    }
}
