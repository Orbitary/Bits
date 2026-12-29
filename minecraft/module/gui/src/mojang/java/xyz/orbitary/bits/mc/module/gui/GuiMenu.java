/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.gui;

import net.kyori.adventure.text.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import org.jetbrains.annotations.Nullable;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.module.gui.ClickType;
import xyz.orbitary.bits.module.gui.Frame;
import xyz.orbitary.bits.module.gui.GuiSlot;
import xyz.orbitary.bits.module.gui.GuiType;
import xyz.orbitary.bits.module.gui.SlotType;
import xyz.orbitary.bits.module.gui.Window;
import xyz.orbitary.bits.util.component.Offset;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A vanilla menu that shows one {@link Window}. Its slots are the menu slots, then 27 inventory slots and 9 hotbar
 * slots. The player slots belong to the menu, so the real inventory is only read and never written. A platform that
 * requires more of its menu subclasses this and supplies that part.
 *
 * @param <I> the platform item type
 *
 * @since 0.4.0
 */
public abstract class GuiMenu<I> extends AbstractContainerMenu {

    private static final List<MenuType<?>> CHESTS = List.of(
      MenuType.GENERIC_9x1,
      MenuType.GENERIC_9x2,
      MenuType.GENERIC_9x3,
      MenuType.GENERIC_9x4,
      MenuType.GENERIC_9x5,
      MenuType.GENERIC_9x6
    );
    private static final int PLAYER_SLOTS = 36;
    private static final int HOTBAR_SIZE = 9;
    private static final int INVENTORY_SIZE = PLAYER_SLOTS - HOTBAR_SIZE;
    private static final int GRID_LEFT = 8;
    private static final int CHEST_GRID_TOP = 18;
    private static final int CHEST_INVENTORY_GAP = 13;
    private static final int HOTBAR_GAP = 58;
    private static final int HOPPER_LEFT = 44;
    private static final int HOPPER_TOP = 20;
    private static final int HOPPER_INVENTORY_TOP = 51;

    private final ServerPlayer player;
    private final GuiSessions<I> sessions;
    private final Window<I> window;
    private final GuiType type;
    private final SimpleContainer menuContainer;
    private final SimpleContainer playerContainer;
    private final ItemStack[] playerOverrides = new ItemStack[PLAYER_SLOTS];
    private int renderedTick = Integer.MIN_VALUE;
    private @Nullable Component lastTitle;
    private net.minecraft.network.chat.Component title = net.minecraft.network.chat.Component.empty();

    /**
     * @param containerId the container id of the menu
     * @param player      the player that sees the menu
     * @param sessions    the sessions that own the menu
     * @param window      the window the menu shows
     *
     * @since 0.4.0
     */
    protected GuiMenu(int containerId, ServerPlayer player, GuiSessions<I> sessions, Window<I> window) {
        super(menuType(window.gui().type()), containerId);
        this.player = player;
        this.sessions = sessions;
        this.window = window;
        this.type = window.gui().type();
        this.menuContainer = new SimpleContainer(type.size());
        this.playerContainer = new SimpleContainer(PLAYER_SLOTS);
        for (GuiSlot slot : type.slots()) {
            Offset at = menuPosition(type, slot.index());
            addSlot(new VersionedSlot(menuContainer, slot.index(), at.x(), at.y(), slot));
        }
        for (int index = PLAYER_SLOTS - INVENTORY_SIZE; index < PLAYER_SLOTS; index++) {
            addPlayerSlot(index);
        }
        for (int index = 0; index < HOTBAR_SIZE; index++) {
            addPlayerSlot(index);
        }
        refresh();
    }

    /**
     * @return the container that holds the menu slots, so a platform can wrap it in its own inventory view
     *
     * @since 0.4.0
     */
    protected final Container menuContainer() {
        return menuContainer;
    }

    net.minecraft.network.chat.Component title() {
        return title;
    }

    @Override
    public void broadcastChanges() {
        if (player.tickCount != renderedTick) refresh();
        super.broadcastChanges();
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput containerInput, Player clicker) {
        ClickType click = clickType(containerInput, buttonNum);
        GuiSlot slot = guiSlot(slotIndex);
        if (click == null || slot == null) return;
        try {
            window.click(slot, click, player.tickCount);
        } catch (RuntimeException exception) {
            Logger.exception("A GUI click handler failed in " + window.gui().key(), exception);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player clicker, int slotIndex) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player clicker) {
        return true;
    }

    @Override
    public void removed(Player closer) {
        super.removed(closer);
        sessions.closed(player);
    }

    private void refresh() {
        renderedTick = player.tickCount;
        Frame<I> frame = window.render(player.tickCount);
        if (frame != null) applyFrame(frame);
        for (int index = 0; index < PLAYER_SLOTS; index++) {
            ItemStack override = playerOverrides[index];
            playerContainer.setItem(index, override != null ? override.copy() : inventorySlot(index).copy());
        }
        if (frame != null) updateTitle(frame.title());
    }

    private void applyFrame(Frame<I> frame) {
        for (GuiSlot slot : type.slots()) {
            menuContainer.setItem(slot.index(), stack(frame, slot));
        }
        Arrays.fill(playerOverrides, null);
        for (int index = 0; index < PLAYER_SLOTS; index++) {
            GuiSlot slot = GuiSlot.of(SlotType.PLAYER, index);
            if (frame.items().containsKey(slot)) playerOverrides[index] = stack(frame, slot);
        }
    }

    private void updateTitle(Component next) {
        if (next.equals(lastTitle)) return;
        boolean shown = lastTitle != null;
        lastTitle = next;
        title = sessions.platform().toComponent(next);
        if (shown) {
            player.connection.send(new ClientboundOpenScreenPacket(containerId, getType(), title));
            sendAllDataToRemote();
        }
    }

    private ItemStack stack(Frame<I> frame, GuiSlot slot) {
        I item = frame.items().get(slot);
        if (item == null) return ItemStack.EMPTY;
        ItemStack stack = sessions.platform().toItemStack(sessions.platform().transform(item, window.viewer()));
        List<String> states = frame.states().get(slot);
        if (states == null || states.isEmpty()) return stack;
        CustomModelData data = stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
        List<String> strings = new ArrayList<>(data.strings());
        for (String state : states) {
            strings.remove(state);
            strings.add(state);
        }
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(data.floats(), data.flags(), strings, data.colors()));
        return stack;
    }

    private ItemStack inventorySlot(int index) {
        return player.getInventory().getItem(index);
    }

    private void addPlayerSlot(int index) {
        Offset at = playerPosition(type, index);
        addSlot(new VersionedSlot(playerContainer, index, at.x(), at.y(), GuiSlot.of(SlotType.PLAYER, index)));
    }

    private @Nullable GuiSlot guiSlot(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= slots.size()) return null;
        if (slotIndex < type.size()) return GuiSlot.of(slotIndex);
        int offset = slotIndex - type.size();
        return GuiSlot.of(SlotType.PLAYER, offset < INVENTORY_SIZE ? offset + HOTBAR_SIZE : offset - INVENTORY_SIZE);
    }

    private static @Nullable ClickType clickType(ContainerInput containerInput, int buttonNum) {
        if (containerInput == ContainerInput.CLONE) return ClickType.MIDDLE;
        if (containerInput == ContainerInput.THROW) return ClickType.DROP;
        if (containerInput != ContainerInput.PICKUP) return null;
        if (buttonNum == 0) return ClickType.LEFT;
        if (buttonNum == 1) return ClickType.RIGHT;
        return null;
    }

    private static MenuType<?> menuType(GuiType type) {
        return type.isHopper() ? MenuType.HOPPER : CHESTS.get(type.rows() - 1);
    }

    private static Offset menuPosition(GuiType type, int index) {
        if (type.isHopper()) return Offset.of(HOPPER_LEFT + index * SLOT_SIZE, HOPPER_TOP);
        return Offset.of(GRID_LEFT + index % SLOTS_PER_ROW * SLOT_SIZE, CHEST_GRID_TOP + index / SLOTS_PER_ROW * SLOT_SIZE);
    }

    private static Offset playerPosition(GuiType type, int index) {
        int top = type.isHopper() ? HOPPER_INVENTORY_TOP : CHEST_GRID_TOP + type.rows() * SLOT_SIZE + CHEST_INVENTORY_GAP;
        int row = index / SLOTS_PER_ROW;
        int y = row == 0 ? top + HOTBAR_GAP : top + (row - 1) * SLOT_SIZE;
        return Offset.of(GRID_LEFT + index % SLOTS_PER_ROW * SLOT_SIZE, y);
    }

}
