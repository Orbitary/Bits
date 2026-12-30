/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import net.kyori.adventure.key.Key;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.InteractionHand;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;
import xyz.orbitary.bits.BitsPaper;
import xyz.orbitary.bits.lifecycle.manager.BitsModule;
import xyz.orbitary.bits.mc.module.item.ClickGuard;
import xyz.orbitary.bits.mc.module.item.CooldownReservations;
import xyz.orbitary.bits.mc.module.item.ItemEngine;
import xyz.orbitary.bits.mc.module.item.ItemViews;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemDispatcher;
import xyz.orbitary.bits.module.item.ItemRegistry;
import xyz.orbitary.bits.module.item.ItemValue;
import xyz.orbitary.bits.module.item.LoreLayout;
import xyz.orbitary.bits.module.item.Trigger;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The custom items of a Paper server. Build the registry, then call {@link #startup}. Stacks reach players through
 * {@link #give}, and each change to a player's items runs on that player's thread.
 *
 * @since 0.4.0
 */
public final class PaperItems implements BitsModule, Listener {

    private final ItemRegistry<PaperItemDefinition> registry;
    private final PaperItemPlatform platform;
    private final ItemEngine<PaperItemDefinition> engine;
    private final CooldownReservations cooldowns = CooldownReservations.of();
    private final ClickGuard clicks = ClickGuard.of();
    private final PaperItemUpdates updates;
    private boolean entityClicks = true;
    private @Nullable PaperItemViews views;
    private @Nullable PaperItemListener listener;

    /**
     * @param namespace the namespace of bare item IDs
     * @param layout    the layout that turns definitions into lore
     *
     * @since 0.4.0
     */
    public PaperItems(String namespace, LoreLayout layout) {
        this.registry = new ItemRegistry<>(namespace);
        this.platform = new PaperItemPlatform(layout);
        this.engine = new ItemEngine<>(platform);
        this.updates = new PaperItemUpdates(engine);
    }

    /**
     * Runs before every {@code define}, so that items can share settings such as their rarity.
     *
     * @param defaults the settings that every definition starts with
     *
     * @since 0.4.0
     */
    public void defaults(Consumer<? super PaperItemDefinition> defaults) {
        platform.defaults(defaults);
    }

    /**
     * @return the registry where items are registered before {@link #startup}
     *
     * @since 0.4.0
     */
    public ItemRegistry<PaperItemDefinition> registry() {
        return registry;
    }

    /**
     * @return the engine that builds, reads, updates, renders and dispatches the items
     *
     * @since 0.4.0
     */
    public ItemEngine<PaperItemDefinition> engine() {
        return engine;
    }

    /**
     * Builds the items and starts listening to joins, pickups, container opens and the item views. Call it once the
     * registry is complete.
     *
     * @since 0.4.0
     */
    @Override
    public void startup() {
        engine.start(registry);
        ItemViews.install(engine.view());
        views = new PaperItemViews(BitsPaper.get().plugin());
        listener = new PaperItemListener(this);
        Bukkit.getPluginManager().registerEvents(views, BitsPaper.get().plugin());
        Bukkit.getPluginManager().registerEvents(updates, BitsPaper.get().plugin());
        Bukkit.getPluginManager().registerEvents(listener, BitsPaper.get().plugin());
        Bukkit.getPluginManager().registerEvents(this, BitsPaper.get().plugin());
        views.installOnline();
    }

    /**
     * Restores the vanilla container synchronisers and stops listening.
     *
     * @since 0.4.0
     */
    @Override
    public void shutdown() {
        if (views != null) {
            views.shutdown();
            HandlerList.unregisterAll(views);
            views = null;
        }
        HandlerList.unregisterAll(updates);
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
        HandlerList.unregisterAll(this);
    }

    /**
     * Switches the sources of {@code RIGHT_CLICK_ENTITY} and {@code CLICKED} on or off. Turn them off when the plugin
     * dispatches those triggers itself, so that a click is not handled twice. Call it before {@link #startup}.
     *
     * @param enabled whether this module dispatches {@code RIGHT_CLICK_ENTITY} and {@code CLICKED}
     *
     * @since 0.4.0
     */
    public void entityClicks(boolean enabled) {
        entityClicks = enabled;
    }

    boolean entityClicks() {
        return entityClicks;
    }

    boolean usable(Entity entity, CustomItem<PaperItemDefinition> item) {
        return engine.definition(item).isAlwaysUsable() || new ItemUseEvent(entity, item).callEvent();
    }

    boolean unknown(ItemStack stack) {
        return engine.id(CraftItemStack.unwrap(stack)).isPresent() && item(stack).isEmpty();
    }

    void entityClicked(Player player, EquipmentSlot hand) {
        clicks.click(player.getUniqueId(), interactionHand(hand), Bukkit.getCurrentTick());
    }

    boolean skipAirUse(Player player, EquipmentSlot hand) {
        return clicks.skipUse(player.getUniqueId(), interactionHand(hand), Bukkit.getCurrentTick());
    }

    private static InteractionHand interactionHand(EquipmentSlot hand) {
        return hand == EquipmentSlot.OFF_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    /**
     * @param type the class of the item, declared with {@code ItemInfo} on the class
     * @param <T>  the item type
     *
     * @return a new stack of the item
     *
     * @throws IllegalArgumentException when no item of the class is registered
     *
     * @since 0.4.0
     */
    public <T extends CustomItem<PaperItemDefinition>> ItemStack stack(Class<T> type) {
        return stack(registry.item(type).orElseThrow(() -> new IllegalArgumentException("No custom item of " + type.getName())));
    }

    /**
     * @param type   the class of the item, declared with {@code ItemInfo} on the class
     * @param amount the number of items in the stack
     * @param <T>    the item type
     *
     * @return a new stack of the item with the amount
     *
     * @throws IllegalArgumentException when no item of the class is registered
     *
     * @since 0.4.0
     */
    public <T extends CustomItem<PaperItemDefinition>> ItemStack stack(Class<T> type, int amount) {
        ItemStack stack = stack(type);
        stack.setAmount(amount);
        return stack;
    }

    /**
     * @param item the registered item
     *
     * @return a new stack of the item
     *
     * @since 0.4.0
     */
    public ItemStack stack(CustomItem<PaperItemDefinition> item) {
        return CraftItemStack.asBukkitCopy(engine.stack(item));
    }

    /**
     * @param stack the stack to read, which is not copied
     *
     * @return the registered item of the stack
     *
     * @since 0.4.0
     */
    public Optional<CustomItem<PaperItemDefinition>> item(ItemStack stack) {
        return engine.item(CraftItemStack.unwrap(stack));
    }

    /**
     * @param stack the stack to read
     * @param value the value to read
     * @param <T>   the value type
     *
     * @return the value of the stack, else of the definition, else the default
     *
     * @since 0.4.0
     */
    public <T> T value(ItemStack stack, ItemValue<T> value) {
        return engine.value(CraftItemStack.unwrap(stack), value);
    }

    /**
     * Saves a value on the stack, so that it wins over the definition from then on.
     *
     * @param stack the custom item stack to change
     * @param value the value to save
     * @param data  the value to save
     * @param <T>   the value type
     *
     * @throws IllegalArgumentException when the stack is not a custom item
     *
     * @since 0.4.0
     */
    public <T> void value(ItemStack stack, ItemValue<T> value, T data) {
        engine.value(CraftItemStack.unwrap(stack), value, data);
    }

    /**
     * Gives a stack to a player after bringing it up to date. The stack is copied, so the argument is not changed.
     *
     * @param player the player who receives the stack
     * @param stack  the stack to give
     *
     * @return the stacks that did not fit, by slot, once the player's thread has run the give
     *
     * @since 0.4.0
     */
    public CompletableFuture<Map<Integer, ItemStack>> give(Player player, ItemStack stack) {
        return onPlayer(player, () -> player.getInventory().addItem(CraftItemStack.asBukkitCopy(engine.update(CraftItemStack.asNMSCopy(stack)))));
    }

    /**
     * @param player the viewer of the stack
     * @param stack  the stored stack
     *
     * @return a copy with the viewer's name, lore and hidden tooltip lines, and the stored stack is not changed
     *
     * @since 0.4.0
     */
    public ItemStack render(ItemStack stack, Player player) {
        ServerPlayer viewer = ((CraftPlayer) player).getHandle();
        return CraftItemStack.asBukkitCopy(engine.render(CraftItemStack.unwrap(stack), viewer));
    }

    /**
     * Makes every shown stack of the player stale, for example after a change that the lore reads.
     *
     * @param player the player whose shown stacks change
     *
     * @since 0.4.0
     */
    public void refreshView(Player player) {
        engine.refreshView(player.getUniqueId());
    }

    /**
     * @param trigger the kind of use that the platform reported
     * @param context what the handlers know about the use
     * @param <C>     the context type of the trigger
     *
     * @return the result of the dispatch and whether the platform must block vanilla
     *
     * @since 0.4.0
     */
    public <C extends ItemContext> ItemDispatcher.Outcome dispatch(Trigger<C> trigger, C context) {
        return engine.dispatch(trigger, context);
    }

    /**
     * @param oldId the ID that is no longer used
     * @param newId the ID that replaces it
     *
     * @since 0.4.0
     */
    public void replacedBy(Key oldId, Key newId) {
        registry.replacedBy(oldId, newId);
    }

    /**
     * @param player the player who holds the stack
     * @param stack  the stack to check
     *
     * @return whether the stack's cooldown group is busy, by vanilla or by a reservation in this tick
     *
     * @since 0.4.0
     */
    public boolean onCooldown(Player player, ItemStack stack) {
        ItemCooldowns vanilla = ((CraftPlayer) player).getHandle().getCooldowns();
        net.minecraft.world.item.ItemStack handle = CraftItemStack.unwrap(stack);
        return vanilla.isOnCooldown(handle) || cooldowns.reserved(player.getUniqueId(), vanilla.getCooldownGroup(handle));
    }

    /**
     * Reserves the cooldown of the stack's group at once. Vanilla's cooldown is set at the end of the tick.
     *
     * @param player the player who used the stack
     * @param stack  the stack whose group is reserved
     * @param ticks  the length of the cooldown in server ticks
     *
     * @since 0.4.0
     */
    public void reserveCooldown(Player player, ItemStack stack, int ticks) {
        UUID id = player.getUniqueId();
        ItemCooldowns vanilla = ((CraftPlayer) player).getHandle().getCooldowns();
        cooldowns.reserve(id, vanilla.getCooldownGroup(CraftItemStack.unwrap(stack)), ticks);
        player.getScheduler().run(BitsPaper.get().plugin(), _ -> cooldowns.flush(id, vanilla), null);
    }

    /**
     * Drops the cooldown reservations and the per-player state of every item when a player leaves.
     *
     * @param event the quit
     *
     * @since 0.4.0
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        cooldowns.clear(id);
        clicks.clear(id);
        for (CustomItem<PaperItemDefinition> item : registry.items()) {
            item.clearPlayer(id);
        }
    }

    void endHeld(Player player) {
        UUID id = player.getUniqueId();
        for (CustomItem<PaperItemDefinition> item : registry.items()) {
            item.endHeld(id);
        }
    }

    void takeLater(Player player, EquipmentSlot hand, CustomItem<PaperItemDefinition> item, int amount) {
        if (amount < 1) return;
        player.getScheduler().runDelayed(BitsPaper.get().plugin(), _ -> {
            ItemStack held = player.getInventory().getItem(hand);
            if (held.getType().isAir() || this.item(held).orElse(null) != item) return;
            held.setAmount(Math.max(0, held.getAmount() - amount));
            player.getInventory().setItem(hand, held);
        }, null, 1L);
    }

    private <T> CompletableFuture<T> onPlayer(Player player, Supplier<T> action) {
        CompletableFuture<T> future = new CompletableFuture<>();
        player.getScheduler().run(BitsPaper.get().plugin(), _ -> {
            try {
                future.complete(action.get());
            } catch (RuntimeException exception) {
                future.completeExceptionally(exception);
            }
        }, () -> future.completeExceptionally(new IllegalStateException("The player left before the item change ran")));
        return future;
    }
}
