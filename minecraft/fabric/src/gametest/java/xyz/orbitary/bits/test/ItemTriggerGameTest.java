/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.kyori.adventure.key.Key;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import xyz.orbitary.bits.fabric.module.item.FabricItem;
import xyz.orbitary.bits.fabric.module.item.FabricItemDefinition;
import xyz.orbitary.bits.fabric.module.item.FabricItemEvents;
import xyz.orbitary.bits.fabric.module.item.FabricItems;
import xyz.orbitary.bits.fabric.module.item.FabricTriggers;
import xyz.orbitary.bits.module.item.Action;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.LoreLayout;
import xyz.orbitary.bits.module.item.Triggers;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;

public final class ItemTriggerGameTest {
    private static final Key PROBE = Key.key("bits_test:probe");

    @GameTest
    public void leftClickInTheAir(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.LEFT_CLICK, recording(seen, "LEFT_CLICK")));
        scene.player.setPos(0.5, 300.0, 0.5);
        scene.player.setXRot(-90.0F);
        FabricItemEvents.punch(scene.player);
        scene.expect("LEFT_CLICK");
        helper.succeed();
    }

    @GameTest
    public void rightClickInTheAir(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.RIGHT_CLICK, recording(seen, "RIGHT_CLICK")));
        UseItemCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND);
        scene.expect("RIGHT_CLICK");
        helper.succeed();
    }

    @GameTest
    public void clickParentRunsForAirClick(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.CLICK, recording(seen, "CLICK")));
        UseItemCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND);
        scene.expect("CLICK");
        helper.succeed();
    }

    @GameTest
    public void leftClickOnBlock(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.LEFT_CLICK_BLOCK, recording(seen, "LEFT_CLICK_BLOCK")));
        AttackBlockCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND, pos(helper), Direction.UP);
        scene.expect("LEFT_CLICK_BLOCK");
        helper.succeed();
    }

    @GameTest
    public void rightClickOnBlock(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.RIGHT_CLICK_BLOCK, recording(seen, "RIGHT_CLICK_BLOCK")));
        useBlock(helper, scene);
        scene.expect("RIGHT_CLICK_BLOCK");
        helper.succeed();
    }

    @GameTest
    public void clickBlockParentRunsForBlockClick(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.CLICK_BLOCK, recording(seen, "CLICK_BLOCK")));
        useBlock(helper, scene);
        scene.expect("CLICK_BLOCK");
        helper.succeed();
    }

    @GameTest
    public void leftClickOnEntity(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.LEFT_CLICK_ENTITY, recording(seen, "LEFT_CLICK_ENTITY")));
        AttackEntityCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND, target(helper), new net.minecraft.world.phys.EntityHitResult(target(helper)));
        scene.expect("LEFT_CLICK_ENTITY");
        helper.succeed();
    }

    @GameTest
    public void rightClickOnEntity(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.RIGHT_CLICK_ENTITY, recording(seen, "RIGHT_CLICK_ENTITY")));
        UseEntityCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND, target(helper), new net.minecraft.world.phys.EntityHitResult(target(helper)));
        scene.expect("RIGHT_CLICK_ENTITY");
        helper.succeed();
    }

    @GameTest
    public void clickEntityParentRunsForEntityClick(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.CLICK_ENTITY, recording(seen, "CLICK_ENTITY")));
        UseEntityCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND, target(helper), new net.minecraft.world.phys.EntityHitResult(target(helper)));
        scene.expect("CLICK_ENTITY");
        helper.succeed();
    }

    @GameTest
    public void clickedWornItem(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_HELMET, (item, seen) -> item.on(Triggers.CLICKED, recording(seen, "CLICKED")));
        scene.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        LivingEntity target = target(helper);
        target.setItemSlot(EquipmentSlot.HEAD, scene.newStack());
        UseEntityCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND, target, new net.minecraft.world.phys.EntityHitResult(target));
        scene.expect("CLICKED");
        helper.succeed();
    }

    @GameTest
    public void attackByHolder(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(FabricTriggers.ATTACK, recording(seen, "ATTACK")));
        FabricItemEvents.attack(scene.player, 4.0D);
        scene.expect("ATTACK");
        helper.succeed();
    }

    @GameTest
    public void shoot(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.BOW, (item, seen) -> item.on(Triggers.SHOOT, recording(seen, "SHOOT")));
        FabricItemEvents.shoot(scene.player, scene.held, InteractionHand.MAIN_HAND);
        scene.expect("SHOOT");
        helper.succeed();
    }

    @GameTest
    public void consume(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.APPLE, (item, seen) -> item.on(Triggers.CONSUME, recording(seen, "CONSUME")));
        FabricItemEvents.consume(scene.player, scene.held, InteractionHand.MAIN_HAND);
        scene.expect("CONSUME");
        helper.succeed();
    }

    @GameTest
    public void drop(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(Triggers.DROP, recording(seen, "DROP")));
        FabricItemEvents.drop(scene.player);
        scene.expect("DROP");
        helper.succeed();
    }

    @GameTest
    public void equipmentParentRunsForHeldChange(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(Triggers.EQUIPMENT, recording(seen, "EQUIPMENT")));
        FabricItemEvents.equipment(scene.player, Map.of(EquipmentSlot.MAINHAND, scene.held), Map.of());
        scene.expect("EQUIPMENT");
        helper.succeed();
    }

    @GameTest
    public void hold(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(Triggers.HOLD, recording(seen, "HOLD")));
        FabricItemEvents.equipment(scene.player, Map.of(EquipmentSlot.MAINHAND, scene.held), Map.of());
        scene.expect("HOLD");
        helper.succeed();
    }

    @GameTest
    public void release(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(Triggers.RELEASE, recording(seen, "RELEASE")));
        FabricItemEvents.equipment(scene.player, Map.of(EquipmentSlot.MAINHAND, ItemStack.EMPTY), Map.of(EquipmentSlot.MAINHAND, scene.held));
        scene.expect("RELEASE");
        helper.succeed();
    }

    @GameTest
    public void wear(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_HELMET, (item, seen) -> item.on(Triggers.WEAR, recording(seen, "WEAR")));
        FabricItemEvents.equipment(scene.player, Map.of(EquipmentSlot.HEAD, scene.held), Map.of());
        scene.expect("WEAR");
        helper.succeed();
    }

    @GameTest
    public void unwear(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_HELMET, (item, seen) -> item.on(Triggers.UNWEAR, recording(seen, "UNWEAR")));
        FabricItemEvents.equipment(scene.player, Map.of(EquipmentSlot.HEAD, ItemStack.EMPTY), Map.of(EquipmentSlot.HEAD, scene.held));
        scene.expect("UNWEAR");
        helper.succeed();
    }

    @GameTest
    public void cast(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.FISHING_ROD, (item, seen) -> item.on(Triggers.CAST, recording(seen, "CAST")));
        FabricItemEvents.cast(scene.player, InteractionHand.MAIN_HAND);
        scene.expect("CAST");
        helper.succeed();
    }

    @GameTest
    public void fishParentRunsForCast(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.FISHING_ROD, (item, seen) -> item.on(Triggers.FISH, recording(seen, "FISH")));
        FabricItemEvents.cast(scene.player, InteractionHand.MAIN_HAND);
        scene.expect("FISH");
        helper.succeed();
    }

    @GameTest
    public void reelIn(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.FISHING_ROD, (item, seen) -> item.on(Triggers.REEL_IN, recording(seen, "REEL_IN")));
        FabricItemEvents.reelIn(scene.player, scene.held);
        scene.expect("REEL_IN");
        helper.succeed();
    }

    @GameTest
    public void crouchParentRunsForSneak(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(Triggers.CROUCH, recording(seen, "CROUCH")));
        FabricItemEvents.sneak(scene.player, true);
        scene.expect("CROUCH");
        helper.succeed();
    }

    @GameTest
    public void sneak(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(Triggers.SNEAK, recording(seen, "SNEAK")));
        FabricItemEvents.sneak(scene.player, true);
        scene.expect("SNEAK");
        helper.succeed();
    }

    @GameTest
    public void unsneak(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(Triggers.UNSNEAK, recording(seen, "UNSNEAK")));
        FabricItemEvents.sneak(scene.player, false);
        scene.expect("UNSNEAK");
        helper.succeed();
    }

    @GameTest
    public void jump(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item.on(Triggers.JUMP, recording(seen, "JUMP")));
        FabricItemEvents.jump(scene.player);
        scene.expect("JUMP");
        helper.succeed();
    }

    @GameTest
    public void totem(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.TOTEM_OF_UNDYING, (item, seen) -> item.on(Triggers.TOTEM, recording(seen, "TOTEM")));
        FabricItemEvents.totem(scene.player);
        scene.expect("TOTEM");
        helper.succeed();
    }

    @GameTest
    public void unhandledBlockClickRunsBlockAndClickOnceEach(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_SWORD, (item, seen) -> item
          .on(FabricTriggers.RIGHT_CLICK_BLOCK, recording(seen, "RIGHT_CLICK_BLOCK"))
          .on(FabricTriggers.RIGHT_CLICK, recording(seen, "RIGHT_CLICK")));
        useBlock(helper, scene);
        UseItemCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND);
        scene.expect("RIGHT_CLICK_BLOCK", "RIGHT_CLICK");
        helper.succeed();
    }

    @GameTest
    public void miningBlockFiresNoAirLeftClick(GameTestHelper helper) {
        Scene scene = new Scene(helper, Items.DIAMOND_PICKAXE, (item, seen) -> item
          .on(FabricTriggers.LEFT_CLICK_BLOCK, recording(seen, "LEFT_CLICK_BLOCK"))
          .on(FabricTriggers.LEFT_CLICK, recording(seen, "LEFT_CLICK")));
        AttackBlockCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND, pos(helper), Direction.UP);
        FabricItemEvents.punch(scene.player);
        scene.expect("LEFT_CLICK_BLOCK", "LEFT_CLICK");
        helper.succeed();
    }

    private static BlockPos pos(GameTestHelper helper) {
        return helper.absolutePos(BlockPos.ZERO);
    }

    private static void useBlock(GameTestHelper helper, Scene scene) {
        BlockPos pos = pos(helper);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        UseBlockCallback.EVENT.invoker().interact(scene.player, helper.getLevel(), InteractionHand.MAIN_HAND, hit);
    }

    private static LivingEntity target(GameTestHelper helper) {
        return (ArmorStand) helper.spawn(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("armor_stand")), new Vec3(1.0D, 2.0D, 1.0D));
    }

    private static <C extends ItemContext> UnaryOperator<Action<C>> recording(List<String> seen, String name) {
        return action -> action.run(context -> seen.add(name));
    }

    private static ServerPlayer player(GameTestHelper helper) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bits-test"), false);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    private static final class Scene {
        private final GameTestHelper helper;
        private final ServerPlayer player;
        private final FabricItems items;
        private final FabricItem probe;
        private final ItemStack held;
        private final List<String> seen = new ArrayList<>();

        private Scene(GameTestHelper helper, Item base, BiConsumer<FabricItemDefinition, List<String>> behaviour) {
            this.helper = helper;
            this.probe = new FabricItem() {
                @Override
                protected void define(FabricItemDefinition item) {
                    behaviour.accept(item.base(base), seen);
                }
            };
            this.items = new FabricItems("bits_test", new LoreLayout());
            items.registry().register(PROBE, probe);
            items.start(helper.getLevel().getServer());
            this.player = player(helper);
            this.held = items.stack(probe);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
        }

        private ItemStack newStack() {
            return items.stack(probe);
        }

        private void expect(String... expected) {
            helper.assertTrue(seen.equals(List.of(expected)), "expected " + List.of(expected) + ", saw " + seen);
        }
    }
}
