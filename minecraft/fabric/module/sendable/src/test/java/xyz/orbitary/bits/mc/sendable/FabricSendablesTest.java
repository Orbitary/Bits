/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.mc.sendable;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.server.level.ServerPlayer;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import xyz.orbitary.bits.log.BasicLogger;
import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.mc.sendable.impl.SendableState;
import xyz.orbitary.bits.mc.sendable.impl.actionbar.impl.BasicActionbar;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.AbstractBossbar;
import xyz.orbitary.bits.mc.sendable.impl.sidebar.AbstractSidebar;
import xyz.orbitary.bits.mc.sendable.impl.tablist.AbstractTablist;
import xyz.orbitary.bits.mc.sendable.impl.tablist.data.TablistPosition;
import xyz.orbitary.bits.mc.sendable.impl.title.impl.BasicTitle;
import xyz.orbitary.bits.mc.sendable.waypoint.Waypoints;
import xyz.orbitary.bits.util.reflection.ReflectionUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FabricSendablesTest {

    @BeforeAll
    static void setUp() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        new BasicLogger(LoggerFactory.getLogger("test"), Logger.LogFlags.defaultFlags());
        ReflectionUtils.setClassloader(FabricSendablesTest.class.getClassLoader());
    }

    // Proxy fake: no live server player exists in a unit test, so getPlayer() yields an
    // allocated-but-unconstructed ServerPlayer. Managers under test must not call methods
    // on it; the paths exercised here only use getUniqueId()/sendPackets().
    private static final class FakeReceiver implements InvocationHandler {
        private static final ServerPlayer FAKE_PLAYER = allocatePlayer();

        private final UUID uuid = UUID.randomUUID();
        private final List<Packet<?>> packets = new ArrayList<>();

        private static ServerPlayer allocatePlayer() {
            try {
                var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
                field.setAccessible(true);
                return (ServerPlayer)((sun.misc.Unsafe)field.get(null)).allocateInstance(ServerPlayer.class);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }

        FabricReceiver create() {
            return (FabricReceiver)Proxy.newProxyInstance(
              FabricSendablesTest.class.getClassLoader(),
              new Class<?>[]{FabricReceiver.class},
              this
            );
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            return switch (method.getName()) {
                case "getUniqueId" -> uuid;
                case "getPlayer" -> FAKE_PLAYER;
                case "hashCode" -> uuid.hashCode();
                case "equals" -> args[0] instanceof FabricReceiver other && uuid.equals(other.getUniqueId());
                case "toString" -> "FakeReceiver(" + uuid + ")";
                case "sendPackets" -> {
                    if (args[0] instanceof Packet<?> packet) packets.add(packet);
                    else if (args[0] instanceof Collection<?> collection) collection.forEach(packet -> packets.add((Packet<?>)packet));
                    yield Boolean.FALSE;
                }
                default -> {
                    if (!method.isDefault()) throw new UnsupportedOperationException(method.toString());
                    yield MethodHandles.privateLookupIn(method.getDeclaringClass(), MethodHandles.lookup())
                      .unreflectSpecial(method, method.getDeclaringClass())
                      .bindTo(proxy)
                      .invokeWithArguments(args == null ? new Object[0] : args);
                }
            };
        }
    }

    @Test
    void rendersAllSendablesToPackets() {
        FabricSendableOrchestrator orchestrator = new FabricSendableOrchestrator();
        FakeReceiver fake = new FakeReceiver();
        FabricReceiver receiver = fake.create();

        orchestrator.getAllManagers().forEach(manager -> manager.startupReceiver(receiver));

        // startup: sidebar objective add + display, bossbar adds
        assertTrue(fake.packets.stream().anyMatch(ClientboundSetObjectivePacket.class::isInstance), () -> fake.packets.toString());
        assertTrue(fake.packets.stream().anyMatch(ClientboundSetDisplayObjectivePacket.class::isInstance), () -> fake.packets.toString());
        assertTrue(fake.packets.stream().filter(ClientboundBossEventPacket.class::isInstance).count() >= 10, () -> fake.packets.toString());
        fake.packets.clear();

        receiver.addSidebar(new AbstractSidebar() {
            @Override
            public List<Component> content(SendableState state) {
                return List.of(Component.text("hello"), Component.text("world"));
            }

            @Override
            public Component title(SendableState state) {
                return Component.text("Title");
            }
        });
        receiver.addTablist(TablistPosition.HEADER, new AbstractTablist() {
            @Override
            public Component content(SendableState state) {
                return Component.text("header");
            }
        });
        receiver.addTablist(TablistPosition.FOOTER, new AbstractTablist() {
            @Override
            public Component content(SendableState state) {
                return Component.text("footer");
            }
        });
        receiver.addActionbar(BasicActionbar.builder().content(Component.text("action")).build());
        receiver.addTitle(BasicTitle.builder().title(Component.text("title")).subtitle(Component.text("sub")).build());
        receiver.addBossbar(0, new AbstractBossbar() {
            @Override
            public Component content(SendableState state) {
                return Component.text("boss");
            }
        });
        receiver.addWaypoint(Waypoints.location(new xyz.orbitary.bits.mc.world.BlockPos(1, 2, 3), Key.key("bits", "test")));

        for (int i = 0; i < 5; i++) orchestrator.tickAll();

        assertTrue(fake.packets.stream().anyMatch(ClientboundSetScorePacket.class::isInstance), () -> fake.packets.toString());
        assertTrue(fake.packets.stream().anyMatch(ClientboundTabListPacket.class::isInstance), () -> fake.packets.toString());
        assertTrue(fake.packets.stream().anyMatch(ClientboundSetActionBarTextPacket.class::isInstance), () -> fake.packets.toString());
        assertTrue(fake.packets.stream().anyMatch(ClientboundSetTitleTextPacket.class::isInstance), () -> fake.packets.toString());
        assertTrue(fake.packets.stream().anyMatch(ClientboundSetSubtitleTextPacket.class::isInstance), () -> fake.packets.toString());
        assertTrue(fake.packets.stream().anyMatch(ClientboundBossEventPacket.class::isInstance), () -> fake.packets.toString());
        assertTrue(fake.packets.stream().anyMatch(ClientboundTrackedWaypointPacket.class::isInstance), () -> fake.packets.toString());

        // sidebar diff-gating: unchanged content must not re-send score packets
        long scorePackets = fake.packets.stream().filter(ClientboundSetScorePacket.class::isInstance).count();
        fake.packets.clear();
        orchestrator.tickAll();
        assertEquals(0, fake.packets.stream().filter(ClientboundSetScorePacket.class::isInstance).count(),
          () -> "expected no re-sent score packets, scores=" + scorePackets + " packets=" + fake.packets);

        orchestrator.getAllManagers().forEach(manager -> manager.shutdownReceiver(receiver));
        assertTrue(fake.packets.stream().noneMatch(ClientboundResetScorePacket.class::isInstance));
    }

    @Test
    void convertsAdventureComponentsToVanilla() {
        var converted = FabricComponents.asVanilla(Component.text("hi"));
        assertNotNull(converted);
        assertTrue(converted.getString().contains("hi"), () -> converted.getString());
        assertEquals(net.minecraft.network.chat.Component.empty(), FabricComponents.asVanilla(null));
    }

}
