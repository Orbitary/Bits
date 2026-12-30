/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.fabric.module.item;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemDispatcher;
import xyz.orbitary.bits.module.item.ItemResult;
import xyz.orbitary.bits.module.item.ItemSlot;
import xyz.orbitary.bits.module.item.Trigger;
import xyz.orbitary.bits.module.item.Triggers;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Turns vanilla interaction callbacks and the mixin hooks of the custom items into triggers. Every method does nothing
 * when the items are not started, and returns whether vanilla must be blocked where a caller can block it.
 *
 * @since 0.4.0
 */
public final class FabricItemEvents {

    /**
     * Decides whether a player may use a custom item at all. Any listener that answers {@code false} blocks the use.
     *
     * @since 0.4.0
     */
    public static final Event<Use> USE = EventFactory.createArrayBacked(Use.class, listeners -> (entity, item) -> {
        for (Use listener : listeners) {
            if (!listener.allow(entity, item)) return false;
        }
        return true;
    });

    private static boolean registered;

    private FabricItemEvents() {}

    /**
     * Decides whether a holder may use one custom item.
     *
     * @since 0.4.0
     */
    @FunctionalInterface
    public interface Use {

        /**
         * @param entity the entity that uses the item
         * @param item   the item that is used
         *
         * @return whether the use is allowed
         *
         * @since 0.4.0
         */
        boolean allow(LivingEntity entity, CustomItem<FabricItemDefinition> item);
    }

    /**
     * Hooks the Fabric callbacks of the interactions that the items use.
     *
     * @since 0.4.0
     */
    public static synchronized void register() {
        if (registered) return;
        registered = true;
        UseItemCallback.EVENT.register((player, level, hand) -> player instanceof ServerPlayer serverPlayer ? rightClickAir(serverPlayer, hand) : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> player instanceof ServerPlayer serverPlayer ? rightClickBlock(serverPlayer, hand, hit.getBlockPos()) : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> player instanceof ServerPlayer serverPlayer ? leftClickBlock(serverPlayer, hand, pos) : InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> player instanceof ServerPlayer serverPlayer ? leftClickEntity(serverPlayer, hand, entity) : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> player instanceof ServerPlayer serverPlayer ? rightClickEntity(serverPlayer, hand, entity) : InteractionResult.PASS);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) endHeld(player);
        });
    }

    /**
     * Handles a left click in the air, which is a punch that no block or entity click of the same tick took.
     *
     * @param player the player who punches
     *
     * @since 0.4.0
     */
    public static void punch(ServerPlayer player) {
        FabricItems items = FabricItems.current();
        if (items == null || items.clicks.clickedThisTick(player.getUUID(), tick(player))) return;
        if (player.pick(player.blockInteractionRange(), 1.0F, false).getType() != HitResult.Type.MISS) return;
        ItemStack stack = player.getMainHandItem();
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isEmpty() || !items.usable(player, item.get())) return;
        items.dispatch(FabricTriggers.LEFT_CLICK, FabricContexts.Click.of(items, item.get(), player, ItemSlot.MAIN_HAND, stack));
    }

    /**
     * Handles a direct attack of a player with a custom item.
     *
     * @param attacker the player who attacks
     * @param damage   the damage that vanilla would deal
     *
     * @return the damage to deal, or an empty value when vanilla must not attack
     *
     * @since 0.4.0
     */
    public static OptionalDouble attack(ServerPlayer attacker, double damage) {
        FabricItems items = FabricItems.current();
        if (items == null) return OptionalDouble.of(damage);
        ItemStack stack = attacker.getMainHandItem();
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isEmpty()) return OptionalDouble.of(damage);
        if (!items.usable(attacker, item.get())) return OptionalDouble.empty();
        FabricContexts.Attack context = FabricContexts.Attack.of(items, item.get(), attacker, stack, damage);
        if (items.dispatch(FabricTriggers.ATTACK, context).blocksVanilla()) return OptionalDouble.empty();
        return OptionalDouble.of(context.damage());
    }

    /**
     * Handles a shot with a bow or a crossbow. Only players are reported, as the design requires.
     *
     * @param shooter the entity that shoots
     * @param weapon  the bow or crossbow stack
     * @param hand    the hand that holds the weapon
     *
     * @return whether vanilla must not shoot
     *
     * @since 0.4.0
     */
    public static boolean shoot(LivingEntity shooter, ItemStack weapon, InteractionHand hand) {
        FabricItems items = FabricItems.current();
        if (items == null || !(shooter instanceof ServerPlayer player)) return false;
        Optional<CustomItem<FabricItemDefinition>> item = held(items, weapon);
        boolean blocked = item.isEmpty()
          ? items.unknown(weapon)
          : !items.usable(player, item.get()) || items.dispatch(Triggers.SHOOT, FabricContexts.Use.of(items, item.get(), player, FabricTriggers.slot(hand), weapon)).blocksVanilla();
        if (blocked) resend(player);
        return blocked;
    }

    /**
     * Handles the end of a use that consumes an item, such as eating, and takes the extra items the handlers asked for.
     *
     * @param entity the entity that consumes the item
     * @param stack  the stack that is consumed
     * @param hand   the hand that holds the stack
     *
     * @return whether vanilla must not finish the use
     *
     * @since 0.4.0
     */
    public static boolean consume(LivingEntity entity, ItemStack stack, InteractionHand hand) {
        FabricItems items = FabricItems.current();
        if (items == null || stack.isEmpty() || !stack.has(DataComponents.CONSUMABLE)) return false;
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isEmpty()) {
            boolean unknown = items.unknown(stack);
            if (unknown) resend(entity);
            return unknown;
        }
        if (!items.usable(entity, item.get())) {
            resend(entity);
            return true;
        }
        FabricContexts.Consume use = FabricContexts.Consume.of(items, item.get(), entity, FabricTriggers.slot(hand), stack);
        boolean blocked = items.dispatch(Triggers.CONSUME, use).blocksVanilla();
        if (entity instanceof ServerPlayer player) {
            items.takeLater(player, hand, item.get(), use.consumed() - (blocked || player.isCreative() ? 0 : 1));
        }
        if (blocked) resend(entity);
        return blocked;
    }

    /**
     * Handles a drop of the held item of a player.
     *
     * @param player the player who drops the item
     *
     * @return whether vanilla must not drop the item
     *
     * @since 0.4.0
     */
    public static boolean drop(ServerPlayer player) {
        FabricItems items = FabricItems.current();
        if (items == null) return false;
        ItemStack stack = player.getMainHandItem();
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isEmpty()) return false;
        boolean blocked = items.dispatch(Triggers.DROP, FabricContexts.Use.of(items, item.get(), player, ItemSlot.MAIN_HAND, stack)).blocksVanilla();
        if (blocked) resend(player);
        return blocked;
    }

    /**
     * Handles a change of the crouch state of a player, for every item in an active slot.
     *
     * @param player   the player who crouches or stands up
     * @param sneaking whether the player now crouches
     *
     * @return whether vanilla must not change the state
     *
     * @since 0.4.0
     */
    public static boolean sneak(ServerPlayer player, boolean sneaking) {
        FabricItems items = FabricItems.current();
        if (items == null) return false;
        Trigger<ItemContext> trigger = sneaking ? Triggers.SNEAK : Triggers.UNSNEAK;
        boolean blocked = false;
        for (EquipmentSlot slot : FabricTriggers.ACTIVE_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
            if (item.isPresent() && items.dispatch(trigger, FabricContexts.Use.of(items, item.get(), player, FabricTriggers.slot(slot), stack)).blocksVanilla()) {
                blocked = true;
            }
        }
        return blocked;
    }

    /**
     * Handles a jump of a living entity, for every item in an active slot.
     *
     * @param entity the entity that jumps
     *
     * @return whether vanilla must not jump
     *
     * @since 0.4.0
     */
    public static boolean jump(LivingEntity entity) {
        FabricItems items = FabricItems.current();
        if (items == null) return false;
        boolean blocked = false;
        for (EquipmentSlot slot : FabricTriggers.ACTIVE_SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
            if (item.isPresent() && items.dispatch(Triggers.JUMP, FabricContexts.Use.of(items, item.get(), entity, FabricTriggers.slot(slot), stack)).blocksVanilla()) {
                blocked = true;
            }
        }
        return blocked;
    }

    /**
     * Handles the use of a totem of undying by a living entity, when the custom item of a hand carries the protection.
     *
     * @param entity the entity that would die
     *
     * @return whether vanilla must not protect the entity
     *
     * @since 0.4.0
     */
    public static boolean totem(LivingEntity entity) {
        FabricItems items = FabricItems.current();
        if (items == null) return false;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = entity.getItemInHand(hand);
            if (stack.get(DataComponents.DEATH_PROTECTION) == null) continue;
            Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
            if (item.isEmpty()) return false;
            boolean blocked = items.dispatch(Triggers.TOTEM, FabricContexts.Use.of(items, item.get(), entity, FabricTriggers.slot(hand), stack)).blocksVanilla();
            if (blocked) resend(entity);
            return blocked;
        }
        return false;
    }

    /**
     * Handles the changes of the equipment of a living entity. Removals run first, then additions.
     *
     * @param holder   the entity whose equipment changed
     * @param changed  the new stacks of the changed slots
     * @param previous the stacks that the entity had before, by slot
     *
     * @since 0.4.0
     */
    public static void equipment(LivingEntity holder, Map<EquipmentSlot, ItemStack> changed, Map<EquipmentSlot, ItemStack> previous) {
        FabricItems items = FabricItems.current();
        if (items == null) return;
        changed.forEach((slot, stack) -> {
            ItemStack old = previous.getOrDefault(slot, ItemStack.EMPTY);
            if (!ItemStack.isSameItemSameComponents(old, stack)) equipmentChange(items, holder, slot, old, false);
        });
        changed.forEach((slot, stack) -> {
            ItemStack old = previous.getOrDefault(slot, ItemStack.EMPTY);
            if (!ItemStack.isSameItemSameComponents(old, stack)) equipmentChange(items, holder, slot, stack, true);
        });
    }

    /**
     * Handles the cast of a fishing line, which happens when the player has no line out.
     *
     * @param player the player who casts
     * @param hand   the hand that holds the rod
     *
     * @return whether vanilla must not cast
     *
     * @since 0.4.0
     */
    public static boolean cast(Player player, InteractionHand hand) {
        FabricItems items = FabricItems.current();
        if (items == null || !(player instanceof ServerPlayer serverPlayer) || player.fishing != null) return false;
        ItemStack stack = player.getItemInHand(hand);
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isEmpty()) return false;
        boolean blocked = !items.usable(serverPlayer, item.get())
          || items.dispatch(Triggers.CAST, FabricContexts.Use.of(items, item.get(), serverPlayer, FabricTriggers.slot(hand), stack)).blocksVanilla();
        if (blocked) resend(serverPlayer);
        return blocked;
    }

    /**
     * Handles the reel-in of a fishing line by the rod that the owner holds.
     *
     * @param owner the owner of the fishing line
     * @param rod   the rod stack that reels in
     *
     * @return whether vanilla must not reel in
     *
     * @since 0.4.0
     */
    public static boolean reelIn(@Nullable Player owner, ItemStack rod) {
        FabricItems items = FabricItems.current();
        if (items == null || !(owner instanceof ServerPlayer player)) return false;
        Optional<CustomItem<FabricItemDefinition>> item = held(items, rod);
        if (item.isEmpty()) return false;
        InteractionHand hand = player.getMainHandItem() == rod ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        boolean blocked = items.dispatch(Triggers.REEL_IN, FabricContexts.Use.of(items, item.get(), player, FabricTriggers.slot(hand), rod)).blocksVanilla();
        if (blocked) resend(player);
        return blocked;
    }

    private static InteractionResult rightClickAir(ServerPlayer player, InteractionHand hand) {
        FabricItems items = FabricItems.current();
        if (items == null || items.clicks.skipUse(player.getUUID(), hand, tick(player))) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isEmpty()) return items.unknown(stack) ? block(player) : InteractionResult.PASS;
        if (!items.usable(player, item.get())) return block(player);
        return result(player, hand, stack, items.dispatch(FabricTriggers.RIGHT_CLICK, FabricContexts.Click.of(items, item.get(), player, FabricTriggers.slot(hand), stack)));
    }

    private static InteractionResult rightClickBlock(ServerPlayer player, InteractionHand hand, BlockPos pos) {
        FabricItems items = FabricItems.current();
        if (items == null) return InteractionResult.PASS;
        items.clicks.click(player.getUUID(), hand, tick(player));
        ItemStack stack = player.getItemInHand(hand);
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isEmpty()) return items.unknown(stack) ? block(player) : InteractionResult.PASS;
        if (!items.usable(player, item.get())) return block(player);
        return result(player, hand, stack, items.dispatch(FabricTriggers.RIGHT_CLICK_BLOCK, FabricContexts.ClickBlock.of(items, item.get(), player, FabricTriggers.slot(hand), stack, pos)));
    }

    private static InteractionResult leftClickBlock(ServerPlayer player, InteractionHand hand, BlockPos pos) {
        FabricItems items = FabricItems.current();
        if (items == null) return InteractionResult.PASS;
        items.clicks.click(player.getUUID(), hand, tick(player));
        ItemStack stack = player.getItemInHand(hand);
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isEmpty()) return InteractionResult.PASS;
        if (!items.usable(player, item.get())) return block(player);
        return result(player, hand, stack, items.dispatch(FabricTriggers.LEFT_CLICK_BLOCK, FabricContexts.ClickBlock.of(items, item.get(), player, FabricTriggers.slot(hand), stack, pos)));
    }

    private static InteractionResult leftClickEntity(ServerPlayer player, InteractionHand hand, Entity target) {
        FabricItems items = FabricItems.current();
        if (items == null) return InteractionResult.PASS;
        items.clicks.click(player.getUUID(), hand, tick(player));
        ItemStack stack = player.getItemInHand(hand);
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isEmpty()) return InteractionResult.PASS;
        if (!items.usable(player, item.get())) return block(player);
        return result(player, hand, stack, items.dispatch(FabricTriggers.LEFT_CLICK_ENTITY, FabricContexts.EntityClick.of(items, item.get(), player, FabricTriggers.slot(hand), stack, target)));
    }

    private static InteractionResult rightClickEntity(ServerPlayer player, InteractionHand hand, Entity target) {
        FabricItems items = FabricItems.current();
        if (items == null) return InteractionResult.PASS;
        items.clicks.click(player.getUUID(), hand, tick(player));
        if (!items.entityClicks()) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        Optional<CustomItem<FabricItemDefinition>> item = held(items, stack);
        if (item.isPresent()) {
            if (!items.usable(player, item.get())) return block(player);
            InteractionResult result = result(player, hand, stack, items.dispatch(FabricTriggers.RIGHT_CLICK_ENTITY, FabricContexts.EntityClick.of(items, item.get(), player, FabricTriggers.slot(hand), stack, target)));
            if (result != InteractionResult.PASS) return result;
        }
        if (!(target instanceof LivingEntity clicked)) return InteractionResult.PASS;
        boolean blocked = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) continue;
            ItemStack worn = clicked.getItemBySlot(slot);
            Optional<CustomItem<FabricItemDefinition>> wornItem = held(items, worn);
            if (wornItem.isPresent() && items.dispatch(Triggers.CLICKED, FabricContexts.Use.of(items, wornItem.get(), clicked, FabricTriggers.slot(slot), worn)).blocksVanilla()) {
                blocked = true;
            }
        }
        return blocked ? block(player) : InteractionResult.PASS;
    }

    private static void equipmentChange(FabricItems items, LivingEntity holder, EquipmentSlot slot, ItemStack stack, boolean added) {
        boolean hand = slot.getType() == EquipmentSlot.Type.HAND;
        if (!hand && !slot.isArmor()) return;
        Trigger<ItemContext> trigger = hand ? (added ? Triggers.HOLD : Triggers.RELEASE) : (added ? Triggers.WEAR : Triggers.UNWEAR);
        held(items, stack).ifPresent(item -> {
            items.dispatch(trigger, FabricContexts.Use.of(items, item, holder, FabricTriggers.slot(slot), stack));
            if (!added) item.endHeld(holder.getUUID(), FabricTriggers.slot(slot));
        });
    }

    private static void endHeld(ServerPlayer player) {
        FabricItems items = FabricItems.current();
        if (items != null) items.endHeld(player);
    }

    private static Optional<CustomItem<FabricItemDefinition>> held(FabricItems items, ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : items.item(stack);
    }

    private static InteractionResult result(ServerPlayer player, InteractionHand hand, ItemStack stack, ItemDispatcher.Outcome outcome) {
        if (outcome.result() == ItemResult.SUCCESS) player.swingAndResetAttackStrength(hand, stack.getInteractAnimation(), true);
        if (!outcome.blocksVanilla()) return InteractionResult.PASS;
        resend(player);
        return outcome.result() == ItemResult.SUCCESS ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private static InteractionResult block(ServerPlayer player) {
        resend(player);
        return InteractionResult.FAIL;
    }

    private static void resend(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) player.containerMenu.sendAllDataToRemote();
    }

    private static long tick(ServerPlayer player) {
        return player.level().getServer().getTickCount();
    }
}
