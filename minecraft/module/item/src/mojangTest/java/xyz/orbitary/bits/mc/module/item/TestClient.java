/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.module.item;

import com.google.common.hash.HashCode;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.DynamicOps;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.network.Connection;
import net.minecraft.network.HashedPatchMap;
import net.minecraft.network.HashedStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.HashOps;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;

final class TestClient {
    final ServerPlayer server;
    final Player client;
    private final EmbeddedChannel channel;
    private final HashedPatchMap.HashGenerator hasher;

    TestClient(ServerLevel level, GameType mode, String language) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bits-test"), false);
        server = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), language(language));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        channel = new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, server, cookie);
        server.setGameMode(mode);
        server.getInventory().clearContent();
        client = new Player(level, new GameProfile(UUID.randomUUID(), "test-mock-player")) {
            @Override
            public GameType gameMode() {
                return mode;
            }

            @Override
            public boolean isClientAuthoritative() {
                return false;
            }
        };
        ignoreCraftingGrid(client);
        DynamicOps<HashCode> ops = level.registryAccess().createSerializationContext(HashOps.CRC32C_INSTANCE);
        hasher = component -> component.encodeValue(ops).getOrThrow(IllegalStateException::new).asInt();
        tick();
    }

    private static void ignoreCraftingGrid(Player player) {
        InventoryMenu menu = new InventoryMenu(player.getInventory(), false, player) {
            @Override
            public void slotsChanged(Container container) {}
        };
        try {
            Field field = Player.class.getDeclaredField("inventoryMenu");
            field.setAccessible(true);
            field.set(player, menu);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot replace the mirror's inventory menu", e);
        }
        player.containerMenu = menu;
    }

    static ClientInformation language(String language) {
        ClientInformation base = ClientInformation.createDefault();
        return new ClientInformation(language, base.viewDistance(), base.chatVisibility(), base.chatColors(), base.modelCustomisation(), base.mainHand(), base.textFilteringEnabled(), base.allowsListing(), base.particleStatus());
    }

    int tick() {
        server.containerMenu.broadcastChanges();
        return receive();
    }

    int receive() {
        int updates = 0;
        channel.runPendingTasks();
        for (Object message = channel.readOutbound(); message != null; message = channel.readOutbound()) {
            switch (message) {
                case ClientboundContainerSetContentPacket packet -> {
                    menu(packet.containerId()).initializeContents(packet.stateId(), packet.items().stream().map(this::wire).toList(), wire(packet.carriedItem()));
                    updates++;
                }
                case ClientboundContainerSetSlotPacket packet -> {
                    menu(packet.getContainerId()).setItem(packet.getSlot(), packet.getStateId(), wire(packet.getItem()));
                    updates++;
                }
                case ClientboundSetCursorItemPacket packet -> {
                    client.containerMenu.setCarried(wire(packet.contents()));
                    updates++;
                }
                case ClientboundSetPlayerInventoryPacket packet -> {
                    client.getInventory().setItem(packet.slot(), wire(packet.contents()));
                    updates++;
                }
                default -> {}
            }
        }
        return updates;
    }

    int click(int slot, int button, ContainerInput input) {
        AbstractContainerMenu menu = client.containerMenu;
        List<ItemStack> before = menu.slots.stream().map(s -> s.getItem().copy()).toList();
        menu.clicked(slot, button, input, client);
        var changed = new Int2ObjectOpenHashMap<HashedStack>();
        for (int i = 0; i < before.size(); i++) {
            ItemStack after = menu.slots.get(i).getItem();
            if (!ItemStack.matches(before.get(i), after)) changed.put(i, HashedStack.create(after, hasher));
        }
        server.connection.handleContainerClick(new ServerboundContainerClickPacket(
          menu.containerId, menu.getStateId(), (short) slot, (byte) button, input, changed, HashedStack.create(menu.getCarried(), hasher)
        ));
        return receive() + tick();
    }

    int creative(int slot, ItemStack stack) {
        client.inventoryMenu.getSlot(slot).setByPlayer(stack.copy());
        server.connection.handleSetCreativeModeSlot(new ServerboundSetCreativeModeSlotPacket((short) slot, wire(stack)));
        return receive() + tick();
    }

    void leave() {
        server.level().getServer().getPlayerList().remove(server);
    }

    private AbstractContainerMenu menu(int id) {
        return id == 0 ? client.inventoryMenu : client.containerMenu;
    }

    private ItemStack wire(ItemStack stack) {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        try {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, stack);
            return ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
        } finally {
            buffer.release();
        }
    }
}
