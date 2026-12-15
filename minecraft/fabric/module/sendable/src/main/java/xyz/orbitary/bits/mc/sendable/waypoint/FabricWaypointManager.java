/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable.waypoint;

import net.kyori.adventure.key.Key;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointStyleAsset;
import net.minecraft.world.waypoints.WaypointStyleAssets;
import net.minecraft.world.waypoints.WaypointTransmitter;
import org.jetbrains.annotations.Nullable;

import xyz.orbitary.bits.mc.sendable.FabricReceiver;
import xyz.orbitary.bits.mc.sendable.Receiver;
import xyz.orbitary.bits.mc.sendable.collection.WeakStorage;
import xyz.orbitary.bits.mc.sendable.impl.SendableHandle;
import xyz.orbitary.bits.mc.sendable.impl.SendableState;
import xyz.orbitary.bits.mc.sendable.impl.waypoint.AbstractLocationWaypoint;
import xyz.orbitary.bits.mc.sendable.impl.waypoint.AbstractTransmittingWaypoint;
import xyz.orbitary.bits.mc.sendable.impl.waypoint.AbstractWaypoint;
import xyz.orbitary.bits.mc.sendable.impl.waypoint.WaypointManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class FabricWaypointManager extends WaypointManager {
    private final Map<UUID, Map<UUID, WaypointTransmitter.Connection>> transmittors = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> tracked = new ConcurrentHashMap<>();

    @Override
    protected void render(Receiver receiver, WeakStorage<? extends AbstractWaypoint> storage) {
        if (!(receiver instanceof FabricReceiver fabricReceiver)) return;

        List<Packet<?>> waypointPackets = new ArrayList<>();

        storage.getAll().forEach(handle -> {
            SendableState state = handle.state(receiver);
            AbstractWaypoint waypointDefinition = handle.definition();

            Key assetKey = waypointDefinition.getAssetKey(state);
            ResourceKey<WaypointStyleAsset> nmsAssetKey = ResourceKey.create(
              WaypointStyleAssets.ROOT_ID,
              Identifier.parse(assetKey.asString())
            );
            Waypoint.Icon icon = new Waypoint.Icon();
            icon.style = nmsAssetKey;
            icon.color = waypointDefinition.getColor(state);

            UUID handleUUID = handle.uuid();

            if (waypointDefinition instanceof AbstractLocationWaypoint locationalWaypoint) {
                var pos = locationalWaypoint.getPosition(state);
                waypointPackets.add(ClientboundTrackedWaypointPacket.addWaypointPosition(
                  handleUUID, icon, new Vec3i(pos.x(), pos.y(), pos.z())
                ));

                tracked.computeIfAbsent(receiver.getUniqueId(), _ -> ConcurrentHashMap.newKeySet()).add(handleUUID);
            } else if (waypointDefinition instanceof AbstractTransmittingWaypoint transmittingWaypoint) {
                UUID receiverUUID = receiver.getUniqueId();
                Map<UUID, WaypointTransmitter.Connection> receiverConnections = transmittors.computeIfAbsent(receiverUUID, _ -> new ConcurrentHashMap<>());

                ServerPlayer serverPlayer = fabricReceiver.getPlayer();
                @Nullable ServerLevel playerLevel = serverPlayer == null ? null : serverPlayer.level();
                @Nullable MinecraftServer server = playerLevel == null ? null : playerLevel.getServer();
                if (serverPlayer == null || server == null) {
                    handle.bits$markForExpire();
                    return;
                }

                server.execute(() -> {
                    if (handle.isExpired()) return;

                    WaypointTransmitter.Connection existing = receiverConnections.get(handleUUID);

                    if (existing == null) {
                        resolveConnection(transmittingWaypoint.getTransmitterUUID(), icon, handleUUID, serverPlayer)
                          .ifPresentOrElse(
                            connection -> {
                                receiverConnections.put(handleUUID, connection);
                                connection.connect();
                            },
                            handle::bits$markForExpire
                          );
                    } else if (existing.isBroken()) {
                        existing.disconnect();
                        receiverConnections.remove(handleUUID);
                        handle.bits$markForExpire();
                    } else {
                        existing.update();
                    }
                });

            } else {
                throw new IllegalStateException("Unknown waypoint type: " + waypointDefinition.getClass());
            }
        });

        fabricReceiver.sendPackets(waypointPackets);
    }


    @Override
    public void onExpire(Receiver receiver, SendableHandle<? extends AbstractWaypoint> handle) {
        super.onExpire(receiver, handle);
        if (!(receiver instanceof FabricReceiver fabricReceiver)) return;

        AbstractWaypoint waypointDefinition = handle.definition();
        UUID waypointUUID = handle.uuid();
        UUID receiverUUID = receiver.getUniqueId();

        if (waypointDefinition instanceof AbstractLocationWaypoint) {
            fabricReceiver.sendPackets(ClientboundTrackedWaypointPacket.removeWaypoint(waypointUUID));
            Set<UUID> receiverTracked = tracked.get(receiverUUID);
            if (receiverTracked != null) {
                receiverTracked.remove(waypointUUID);
                if (receiverTracked.isEmpty()) tracked.remove(receiverUUID);
            }
        } else if (waypointDefinition instanceof AbstractTransmittingWaypoint) {
            Map<UUID, WaypointTransmitter.Connection> receiverConnections = transmittors.get(receiverUUID);
            if (receiverConnections != null) {
                WaypointTransmitter.Connection connection = receiverConnections.remove(waypointUUID);
                if (connection != null) connection.disconnect();
                if (receiverConnections.isEmpty()) transmittors.remove(receiverUUID);
            }
        } else {
            throw new IllegalStateException("Unknown waypoint type: " + waypointDefinition.getClass());
        }
    }


    /**
     * Resolves a {@link WaypointTransmitter.Connection} from a transmitter UUID.
     * Returns a connection that uses the waypoint's custom icon, delegating {@code isBroken()} to
     * the entity's native connection. Override to support packet entity systems.
     * Returns empty if the entity cannot be found - the waypoint will be expired.
     */
    protected Optional<WaypointTransmitter.Connection> resolveConnection(UUID transmitterUUID, Waypoint.Icon icon, UUID handleUUID, ServerPlayer player) {
        @Nullable ServerLevel playerLevel = player.level();
        if (playerLevel == null) return Optional.empty();
        @Nullable MinecraftServer server = playerLevel.getServer();
        if (server == null) return Optional.empty();
        @Nullable Iterable<ServerLevel> levels = server.getAllLevels();
        if (levels == null) return Optional.empty();

        for (ServerLevel level : levels) {
            @Nullable Entity entity = level.getEntity(transmitterUUID);
            if (entity instanceof LivingEntity livingEntity) {
                return livingEntity.makeWaypointConnectionWith(player)
                  .map(inner -> new IconConnection(handleUUID, icon, livingEntity, player, inner));
            }
        }
        return Optional.empty();
    }


    private static class IconConnection implements WaypointTransmitter.Connection {
        private final UUID uuid;
        private final Waypoint.Icon icon;
        private final LivingEntity entity;
        private final ServerPlayer serverPlayer;
        private final WaypointTransmitter.Connection inner;
        private @Nullable BlockPos lastPos;

        IconConnection(UUID uuid, Waypoint.Icon icon, LivingEntity entity, ServerPlayer serverPlayer, WaypointTransmitter.Connection inner) {
            this.uuid = uuid;
            this.icon = icon;
            this.entity = entity;
            this.serverPlayer = serverPlayer;
            this.inner = inner;
        }

        @Override
        public void connect() {
            lastPos = entity.blockPosition();
            serverPlayer.connection.send(ClientboundTrackedWaypointPacket.addWaypointPosition(
              uuid, icon, new Vec3i(lastPos.getX(), lastPos.getY(), lastPos.getZ())
            ));
        }

        @Override
        public void update() {
            BlockPos pos = entity.blockPosition();
            if (Objects.equals(pos, lastPos)) return;
            lastPos = pos;
            serverPlayer.connection.send(ClientboundTrackedWaypointPacket.addWaypointPosition(
              uuid, icon, new Vec3i(pos.getX(), pos.getY(), pos.getZ())
            ));
        }

        @Override
        public void disconnect() {
            serverPlayer.connection.send(ClientboundTrackedWaypointPacket.removeWaypoint(uuid));
        }

        @Override
        public boolean isBroken() {
            return inner.isBroken();
        }

    }


    @Override
    protected void shutdownReceiver(Receiver receiver) {
        super.shutdownReceiver(receiver);
        UUID uuid = receiver.getUniqueId();

        transmittors.remove(uuid);
        tracked.remove(uuid);
    }

}
