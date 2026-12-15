package xyz.orbitary.bits.mc.sendable;

import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import xyz.orbitary.bits.mc.sendable.impl.SendableState;
import xyz.orbitary.bits.mc.sendable.impl.actionbar.impl.BasicActionbar;
import xyz.orbitary.bits.mc.sendable.impl.bossbar.AbstractBossbar;
import xyz.orbitary.bits.mc.sendable.impl.tablist.AbstractTablist;
import xyz.orbitary.bits.mc.sendable.impl.tablist.data.TablistPosition;
import xyz.orbitary.bits.mc.sendable.impl.title.impl.BasicTitle;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


class VelocitySendablesTest {
    private record Call(String method, Object[] args) {}

    @Test
    void rendersActionbarTitleTablistAndBossbarToAudience() {
        List<Call> calls = new ArrayList<>();
        UUID uuid = UUID.randomUUID();

        Player player = (Player)Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Player.class}, (proxy, method, args) -> {
            if (method.getName().equals("getUniqueId")) return uuid;
            if (method.getName().equals("hashCode")) return uuid.hashCode();
            if (method.getName().equals("equals")) return proxy == args[0];
            calls.add(new Call(method.getName(), args));
            return switch (method.getReturnType().getTypeName()) {
                case "boolean" -> false;
                case "int" -> 0;
                case "void" -> null;
                default -> null;
            };
        });

        VelocitySendableOrchestrator orchestrator = new VelocitySendableOrchestrator();
        VelocityReceiver receiver = VelocityReceiver.from(player);

        orchestrator.getAllManagers().forEach(manager -> manager.startupReceiver(receiver));

        receiver.addActionbar(BasicActionbar.builder().content(Component.text("hello")).build());
        receiver.addTitle(BasicTitle.builder().title(Component.text("title")).subtitle(Component.text("sub")).build());
        receiver.addTablist(TablistPosition.HEADER, new AbstractTablist() {
            @Override
            public Component content(SendableState state) {
                return Component.text("header");
            }
        });
        receiver.addBossbar(0, new AbstractBossbar() {
            @Override
            public Component content(SendableState state) {
                return Component.text("boss");
            }
        });

        for (int i = 0; i < 45; i++) orchestrator.tickAll();

        assertTrue(calls.stream().anyMatch(call -> call.method().equals("sendActionBar")), () -> calls.toString());
        assertTrue(calls.stream().anyMatch(call -> call.method().equals("showTitle")), () -> calls.toString());
        assertTrue(calls.stream().anyMatch(call -> call.method().equals("showBossBar")), () -> calls.toString());
        assertTrue(calls.stream().anyMatch(call -> call.method().equals("sendPlayerListHeaderAndFooter")), () -> calls.toString());

        BossBar shown = calls.stream()
          .filter(call -> call.method().equals("showBossBar"))
          .map(call -> (BossBar)call.args()[0])
          .findFirst().orElseThrow();
        assertEquals(Component.text("boss"), shown.name());
    }

}
