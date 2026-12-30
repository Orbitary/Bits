/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item;

import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityEvent;
import xyz.orbitary.bits.module.item.CustomItem;

/**
 * Asks whether an entity may use a custom item right now. Cancel it to refuse the use. Items that are always usable do not
 * fire it.
 *
 * @since 0.4.0
 */
public final class ItemUseEvent extends EntityEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private final CustomItem<PaperItemDefinition> item;
    private boolean cancelled;

    /**
     * @param entity the entity that tries to use the item
     * @param item   the item that is tried
     *
     * @since 0.4.0
     */
    public ItemUseEvent(Entity entity, CustomItem<PaperItemDefinition> item) {
        super(entity);
        this.item = item;
    }

    /**
     * @return the item that is tried
     *
     * @since 0.4.0
     */
    public CustomItem<PaperItemDefinition> item() {
        return item;
    }

    /**
     * @return whether the use is refused
     *
     * @since 0.4.0
     */
    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    /**
     * @param cancel whether the use is refused
     *
     * @since 0.4.0
     */
    @Override
    public void setCancelled(boolean cancel) {
        cancelled = cancel;
    }

    /**
     * @return the handler list of this event
     *
     * @since 0.4.0
     */
    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    /**
     * @return the handler list of this event
     *
     * @since 0.4.0
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
