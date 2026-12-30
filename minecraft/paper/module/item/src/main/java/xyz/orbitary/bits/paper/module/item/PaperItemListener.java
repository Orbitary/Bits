/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import com.destroystokyo.paper.event.entity.EntityJumpEvent;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemDispatcher;
import xyz.orbitary.bits.module.item.ItemResult;
import xyz.orbitary.bits.module.item.ItemSlot;
import xyz.orbitary.bits.module.item.Trigger;
import xyz.orbitary.bits.module.item.Triggers;

import java.util.Map;

final class PaperItemListener implements Listener {

    private final PaperItems items;

    PaperItemListener(PaperItems items) {
        this.items = items;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEquipment(EntityEquipmentChangedEvent event) {
        LivingEntity holder = event.getEntity();
        Map<EquipmentSlot, EntityEquipmentChangedEvent.EquipmentChange> changes = event.getEquipmentChanges();
        changes.forEach((slot, change) -> {
            if (!change.oldItem().isSimilar(change.newItem())) equipment(holder, slot, change.oldItem(), false);
        });
        changes.forEach((slot, change) -> {
            if (!change.oldItem().isSimilar(change.newItem())) equipment(holder, slot, change.newItem(), true);
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK || !(event.getDamager() instanceof LivingEntity attacker)) return;
        ItemStack stack = held(attacker, EquipmentSlot.HAND);
        if (stack == null) return;
        items.item(stack).ifPresent(item -> {
            if (!items.usable(attacker, item)) {
                event.setCancelled(true);
                return;
            }
            ItemDispatcher.Outcome outcome = items.dispatch(PaperTriggers.ATTACK, PaperContexts.Attack.of(items, item, attacker, stack, event));
            if (outcome.blocksVanilla()) event.setCancelled(true);
        });
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack stack = event.getItem();
        EquipmentSlot hand = event.getHand();
        Action action = event.getAction();
        Block block = event.getClickedBlock();
        boolean left = action.isLeftClick();
        if (hand == null || !(left || action.isRightClick())) return;
        if (block == null && !left && items.skipAirUse(player, hand)) return;
        if (stack == null) return;
        if (!left && items.unknown(stack)) event.setCancelled(true);
        items.item(stack).ifPresent(item -> {
            if (!items.usable(player, item)) {
                event.setCancelled(true);
                return;
            }
            ItemSlot slot = PaperTriggers.slot(hand);
            ItemDispatcher.Outcome outcome = block == null
              ? items.dispatch(left ? PaperTriggers.LEFT_CLICK : PaperTriggers.RIGHT_CLICK, PaperContexts.Click.of(items, item, player, slot, stack))
              : items.dispatch(left ? PaperTriggers.LEFT_CLICK_BLOCK : PaperTriggers.RIGHT_CLICK_BLOCK, PaperContexts.ClickBlock.of(items, item, player, slot, stack, block));
            if (outcome.blocksVanilla()) event.setCancelled(true);
            if (outcome.result() == ItemResult.SUCCESS) player.swingHand(hand);
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        EquipmentSlot hand = event.getHand();
        items.entityClicked(player, hand);
        if (!items.entityClicks()) return;
        ItemStack stack = held(player, hand);
        if (stack != null) {
            items.item(stack).ifPresent(item -> {
                if (!items.usable(player, item)) {
                    event.setCancelled(true);
                    return;
                }
                ItemDispatcher.Outcome outcome = items.dispatch(PaperTriggers.RIGHT_CLICK_ENTITY, PaperContexts.EntityClick.of(items, item, player, PaperTriggers.slot(hand), stack, event.getRightClicked()));
                if (outcome.blocksVanilla()) event.setCancelled(true);
                if (outcome.result() == ItemResult.SUCCESS) player.swingHand(hand);
            });
        }
        if (event.getRightClicked() instanceof LivingEntity clicked && clicked.getEquipment() != null) {
            wornClicked(event, clicked);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLeftEntity(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        ItemStack stack = held(player, EquipmentSlot.HAND);
        if (stack == null) return;
        items.item(stack).ifPresent(item -> {
            if (!items.usable(player, item)) {
                event.setCancelled(true);
                return;
            }
            ItemDispatcher.Outcome outcome = items.dispatch(PaperTriggers.LEFT_CLICK_ENTITY, PaperContexts.EntityClick.of(items, item, player, ItemSlot.MAIN_HAND, stack, event.getAttacked()));
            if (outcome.blocksVanilla()) event.setCancelled(true);
        });
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrop(PlayerDropItemEvent event) {
        ItemStack stack = event.getItemDrop().getItemStack();
        items.item(stack).ifPresent(item -> {
            ItemDispatcher.Outcome outcome = items.dispatch(Triggers.DROP, PaperContexts.Use.of(items, item, event.getPlayer(), ItemSlot.MAIN_HAND, stack));
            if (outcome.blocksVanilla()) event.setCancelled(true);
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBowShoot(EntityShootBowEvent event) {
        ItemStack bow = event.getBow();
        if (bow == null) return;
        if (items.unknown(bow)) event.setCancelled(true);
        LivingEntity shooter = event.getEntity();
        items.item(bow).ifPresent(item -> {
            if (!items.usable(shooter, item)) {
                event.setCancelled(true);
                return;
            }
            ItemDispatcher.Outcome outcome = items.dispatch(Triggers.SHOOT, PaperContexts.Use.of(items, item, shooter, PaperTriggers.slot(event.getHand()), bow));
            if (outcome.blocksVanilla()) event.setCancelled(true);
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTotemPop(EntityResurrectEvent event) {
        LivingEntity entity = event.getEntity();
        ItemStack stack = held(entity, event.getHand());
        if (stack == null) return;
        items.item(stack).ifPresent(item -> {
            ItemDispatcher.Outcome outcome = items.dispatch(Triggers.TOTEM, PaperContexts.Use.of(items, item, entity, PaperTriggers.slot(event.getHand()), stack));
            if (outcome.blocksVanilla()) event.setCancelled(true);
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        ItemStack stack = event.getItem();
        if (items.unknown(stack)) event.setCancelled(true);
        items.item(stack).ifPresent(item -> {
            if (!items.usable(player, item)) {
                event.setCancelled(true);
                return;
            }
            PaperContexts.Consume use = PaperContexts.Consume.of(items, item, player, PaperTriggers.slot(event.getHand()), stack);
            ItemDispatcher.Outcome outcome = items.dispatch(Triggers.CONSUME, use);
            if (outcome.blocksVanilla()) event.setCancelled(true);
            int taken = event.isCancelled() || player.getGameMode() == GameMode.CREATIVE ? 0 : 1;
            items.takeLater(player, event.getHand(), item, use.consumed() - taken);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        items.endHeld(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        Trigger<ItemContext> trigger = PaperTriggers.fish(event.getState());
        ItemStack stack = held(player, event.getHand());
        if (stack == null) return;
        items.item(stack).ifPresent(item -> {
            if (!items.usable(player, item)) {
                event.setCancelled(true);
                return;
            }
            ItemDispatcher.Outcome outcome = items.dispatch(trigger, PaperContexts.Use.of(items, item, player, PaperTriggers.slot(event.getHand()), stack));
            if (outcome.blocksVanilla()) event.setCancelled(true);
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        Trigger<ItemContext> trigger = event.isSneaking() ? Triggers.SNEAK : Triggers.UNSNEAK;
        for (EquipmentSlot slot : PaperTriggers.ACTIVE_SLOTS) {
            ItemStack stack = held(event.getPlayer(), slot);
            if (stack == null) continue;
            items.item(stack).ifPresent(item -> {
                ItemDispatcher.Outcome outcome = items.dispatch(trigger, PaperContexts.Use.of(items, item, event.getPlayer(), PaperTriggers.slot(slot), stack));
                if (outcome.blocksVanilla()) event.setCancelled(true);
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onJump(EntityJumpEvent event) {
        LivingEntity entity = event.getEntity();
        for (EquipmentSlot slot : PaperTriggers.ACTIVE_SLOTS) {
            ItemStack stack = held(entity, slot);
            if (stack == null) continue;
            items.item(stack).ifPresent(item -> {
                ItemDispatcher.Outcome outcome = items.dispatch(Triggers.JUMP, PaperContexts.Use.of(items, item, entity, PaperTriggers.slot(slot), stack));
                if (outcome.blocksVanilla()) event.setCancelled(true);
            });
        }
    }

    private void equipment(LivingEntity holder, EquipmentSlot slot, ItemStack stack, boolean added) {
        if (!slot.isHand() && !slot.isArmor()) return;
        Trigger<ItemContext> trigger = slot.isHand() ? (added ? Triggers.HOLD : Triggers.RELEASE) : (added ? Triggers.WEAR : Triggers.UNWEAR);
        items.item(stack).ifPresent(item -> {
            items.dispatch(trigger, PaperContexts.Use.of(items, item, holder, PaperTriggers.slot(slot), stack));
            if (!added) item.endHeld(holder.getUniqueId(), PaperTriggers.slot(slot));
        });
    }

    private void wornClicked(PlayerInteractEntityEvent event, LivingEntity clicked) {
        EntityEquipment equipment = clicked.getEquipment();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) continue;
            ItemStack stack = equipment.getItem(slot);
            items.item(stack).ifPresent(item -> {
                ItemDispatcher.Outcome outcome = items.dispatch(Triggers.CLICKED, PaperContexts.Use.of(items, item, clicked, PaperTriggers.slot(slot), stack));
                if (outcome.blocksVanilla()) event.setCancelled(true);
            });
        }
    }

    private static @Nullable ItemStack held(LivingEntity entity, @Nullable EquipmentSlot slot) {
        EntityEquipment equipment = entity.getEquipment();
        return slot == null || equipment == null ? null : equipment.getItem(slot);
    }
}
