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
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemSlot;
import xyz.orbitary.bits.module.item.ItemValues;

import java.time.Duration;
import java.util.UUID;

/**
 * The contexts that Paper hands to handlers. A handler of a trigger receives one of them, typed by the trigger.
 *
 * @since 0.4.0
 */
public final class PaperContexts {

    private PaperContexts() {}

    /**
     * One use of a custom item by an entity, in one slot.
     *
     * @since 0.4.0
     */
    public static class Use implements ItemContext {

        private final PaperItems items;
        private final CustomItem<PaperItemDefinition> item;
        private final LivingEntity entity;
        private final ItemSlot slot;
        private final ItemStack stack;

        Use(PaperItems items, CustomItem<PaperItemDefinition> item, LivingEntity entity, ItemSlot slot, ItemStack stack) {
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
        public static Use of(PaperItems items, CustomItem<PaperItemDefinition> item, LivingEntity entity, ItemSlot slot, ItemStack stack) {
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
            return entity.getUniqueId();
        }

        /**
         * @return whether the cooldown of the stack's group is busy, for a player holder only
         *
         * @since 0.4.0
         */
        @Override
        public boolean onCooldown() {
            return entity instanceof Player player && items.onCooldown(player, stack);
        }

        /**
         * @param duration the length of the cooldown, or {@code null} for the item's own cooldown
         *
         * @since 0.4.0
         */
        @Override
        public void startCooldown(@Nullable Duration duration) {
            if (!(entity instanceof Player player)) return;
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
            return held != null && held.getAmount() >= amount;
        }

        /**
         * @param amount the number of items to take
         *
         * @since 0.4.0
         */
        @Override
        public void consume(int amount) {
            @Nullable ItemStack held = held();
            if (held == null || held.getAmount() < amount) return;
            held.subtract(amount);
            entity.getEquipment().setItem(PaperTriggers.equipment(slot), held);
        }

        private @Nullable ItemStack held() {
            EntityEquipment equipment = entity.getEquipment();
            if (equipment == null || PaperTriggers.equipment(slot) == null) return null;
            ItemStack held = equipment.getItem(PaperTriggers.equipment(slot));
            return !held.getType().isAir() && items.item(held).orElse(null) == item ? held : null;
        }
    }

    /**
     * A direct attack that an entity makes with a custom item.
     *
     * @since 0.4.0
     */
    public static final class Attack extends Use implements PaperTriggers.AttackContext {

        private final EntityDamageEvent event;

        private Attack(PaperItems items, CustomItem<PaperItemDefinition> item, LivingEntity entity, ItemStack stack, EntityDamageEvent event) {
            super(items, item, entity, ItemSlot.MAIN_HAND, stack);
            this.event = event;
        }

        /**
         * @param items  the items of the server
         * @param item   the item that attacks
         * @param entity the entity that attacks
         * @param stack  the stack that attacks, as it was when the event ran
         * @param event  the damage event of the attack
         *
         * @return the context of the attack
         *
         * @since 0.4.0
         */
        public static Attack of(PaperItems items, CustomItem<PaperItemDefinition> item, LivingEntity entity, ItemStack stack, EntityDamageEvent event) {
            return new Attack(items, item, entity, stack, event);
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
         * @param amount the damage that the attack deals
         *
         * @since 0.4.0
         */
        @Override
        public void damage(double amount) {
            event.setDamage(amount);
        }
    }

    /**
     * A click by a player with a custom item, in the air or on an entity.
     *
     * @since 0.4.0
     */
    public static class Click extends Use implements PaperTriggers.ClickContext {

        private final Player player;

        Click(PaperItems items, CustomItem<PaperItemDefinition> item, Player player, ItemSlot slot, ItemStack stack) {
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
        public static Click of(PaperItems items, CustomItem<PaperItemDefinition> item, Player player, ItemSlot slot, ItemStack stack) {
            return new Click(items, item, player, slot, stack);
        }

        /**
         * @return the player who clicked
         *
         * @since 0.4.0
         */
        @Override
        public Player player() {
            return player;
        }
    }

    /**
     * A click by a player with a custom item on a block.
     *
     * @since 0.4.0
     */
    public static final class ClickBlock extends Click implements PaperTriggers.ClickBlockContext {

        private final Block block;

        private ClickBlock(PaperItems items, CustomItem<PaperItemDefinition> item, Player player, ItemSlot slot, ItemStack stack, Block block) {
            super(items, item, player, slot, stack);
            this.block = block;
        }

        /**
         * @param items  the items of the server
         * @param item   the item that is clicked
         * @param player the player who clicks
         * @param slot   the slot where the item is held
         * @param stack  the stack that was used, as it was when the event ran
         * @param block  the block that was clicked
         *
         * @return the context of the click
         *
         * @since 0.4.0
         */
        public static ClickBlock of(PaperItems items, CustomItem<PaperItemDefinition> item, Player player, ItemSlot slot, ItemStack stack, Block block) {
            return new ClickBlock(items, item, player, slot, stack, block);
        }

        /**
         * @return the block that was clicked
         *
         * @since 0.4.0
         */
        @Override
        public Block block() {
            return block;
        }
    }

    /**
     * A click by a player with a custom item on an entity.
     *
     * @since 0.4.0
     */
    public static final class EntityClick extends Click implements PaperTriggers.EntityClickContext {

        private final Object target;

        private EntityClick(PaperItems items, CustomItem<PaperItemDefinition> item, Player player, ItemSlot slot, ItemStack stack, Object target) {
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
        public static EntityClick of(PaperItems items, CustomItem<PaperItemDefinition> item, Player player, ItemSlot slot, ItemStack stack, Object target) {
            return new EntityClick(items, item, player, slot, stack, target);
        }

        /**
         * @return the entity that was clicked
         *
         * @since 0.4.0
         */
        @Override
        public Object target() {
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

        private Consume(PaperItems items, CustomItem<PaperItemDefinition> item, LivingEntity entity, ItemSlot slot, ItemStack stack) {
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
        public static Consume of(PaperItems items, CustomItem<PaperItemDefinition> item, LivingEntity entity, ItemSlot slot, ItemStack stack) {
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
