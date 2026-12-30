/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.module.item.test;

import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import xyz.orbitary.bits.mc.module.item.ItemTag;
import xyz.orbitary.bits.module.item.CustomItem;
import xyz.orbitary.bits.module.item.ItemContext;
import xyz.orbitary.bits.module.item.ItemInfo;
import xyz.orbitary.bits.module.item.ItemResult;
import xyz.orbitary.bits.module.item.LoreLayout;
import xyz.orbitary.bits.module.item.Trigger;
import xyz.orbitary.bits.module.item.Triggers;
import xyz.orbitary.bits.paper.module.item.PaperItem;
import xyz.orbitary.bits.paper.module.item.PaperItemDefinition;
import xyz.orbitary.bits.paper.module.item.PaperItems;
import xyz.orbitary.bits.paper.module.item.PaperTriggers;

public final class ItemTestPlugin extends JavaPlugin {

    private static final String NAMESPACE = "bitstest";
    @SuppressWarnings("NullAway.Init")
    private PaperItems items;

    @Override
    public void onEnable() {
        items = new PaperItems(NAMESPACE, new LoreLayout());
        items.registry().scan("xyz.orbitary.bits.paper.module.item.test");
        items.startup();
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> event.registrar().register(
          Commands.literal("bitsitemtest").executes(context -> {
              run(context.getSource().getSender());
              return Command.SINGLE_SUCCESS;
          }).build(),
          "Runs the Bits item checks on the main thread"
        ));
    }

    @Override
    public void onDisable() {
        if (items != null) items.shutdown();
    }

    private void run(CommandSender sender) {
        scenario(sender, "buildsPlainItem", () -> {
            ItemStack stack = items.stack(Plain.class);
            check(stack.getType() == Material.PAPER, "base material is paper");
            check(stack.getMaxStackSize() == 16, "component sets the max stack size");
            check(items.item(stack).orElseThrow().getClass() == Plain.class, "the stack is found by its item");
        });
        scenario(sender, "amountIsSet", () -> check(items.stack(Plain.class, 3).getAmount() == 3, "amount is 3"));
        scenario(sender, "templateChildInheritsTemplate", () -> check(items.stack(TemplateChild.class).getMaxStackSize() == 4, "child takes the template's max stack size"));
        scenario(sender, "fieldItemBuilds", () -> {
            CustomItem<PaperItemDefinition> item = items.registry().item(Key.key(NAMESPACE, "field_item")).orElseThrow();
            check(items.stack(item).getMaxStackSize() == 8, "field item max stack size is 8");
        });
        scenario(sender, "unchangedStackIsNotUpdated", () -> {
            net.minecraft.world.item.ItemStack handle = CraftItemStack.asNMSCopy(items.stack(Plain.class));
            check(items.engine().update(handle) == handle, "a current stack is returned as it is");
        });
        scenario(sender, "changedHashIsUpdated", () -> {
            net.minecraft.world.item.ItemStack handle = CraftItemStack.asNMSCopy(items.stack(Plain.class));
            ItemTag tag = ItemTag.read(handle).orElseThrow();
            new ItemTag(tag.id(), tag.hash() + 1, tag.version(), tag.data()).write(handle);
            net.minecraft.world.item.ItemStack updated = items.engine().update(handle);
            check(updated != handle, "a stale hash is rebuilt");
            check(ItemTag.read(updated).orElseThrow().hash() == tag.hash(), "the rebuilt hash is the current one");
        });
        scenario(sender, "itemMetaEditKeepsIdentity", () -> {
            ItemStack stack = items.stack(Plain.class);
            ItemMeta meta = stack.getItemMeta();
            meta.setDisplayName("renamed");
            stack.setItemMeta(meta);
            check(items.item(stack).isPresent(), "bits_item survives an item meta edit");
        });
        RecipeChecks.run(sender, items);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void scenario(CommandSender sender, String name, Runnable check) {
        try {
            check.run();
            sender.sendMessage(name + ": pass");
        } catch (AssertionError | RuntimeException error) {
            sender.sendMessage(name + ": fail, " + error);
        }
    }

    @ItemInfo("plain")
    public static final class Plain extends PaperItem {

        @Override
        protected void define(PaperItemDefinition item) {
            item.base(Material.PAPER).component(DataComponentTypes.MAX_STACK_SIZE, 16);
        }
    }

    public abstract static class Template extends PaperItem {

        @Override
        protected void define(PaperItemDefinition item) {
            item.base(Material.PAPER).component(DataComponentTypes.MAX_STACK_SIZE, 4);
        }
    }

    @ItemInfo("template_child")
    public static final class TemplateChild extends Template {

        @Override
        protected void define(PaperItemDefinition item) {
            super.define(item);
        }
    }

    @ItemInfo("trigger_probe")
    public static final class Probe extends PaperItem {

        @Override
        protected void define(PaperItemDefinition item) {
            item.base(Material.STICK);
            probe(item, PaperTriggers.CLICK, "click");
            probe(item, PaperTriggers.LEFT_CLICK, "left_click");
            probe(item, PaperTriggers.RIGHT_CLICK, "right_click");
            probe(item, PaperTriggers.CLICK_BLOCK, "click_block");
            probe(item, PaperTriggers.CLICK_ENTITY, "click_entity");
            probe(item, PaperTriggers.LEFT_CLICK_BLOCK, "left_click_block");
            probe(item, PaperTriggers.RIGHT_CLICK_BLOCK, "right_click_block");
            probe(item, PaperTriggers.LEFT_CLICK_ENTITY, "left_click_entity");
            probe(item, PaperTriggers.RIGHT_CLICK_ENTITY, "right_click_entity");
            probe(item, Triggers.CLICKED, "clicked");
            probe(item, PaperTriggers.ATTACK, "attack");
            probe(item, Triggers.SHOOT, "shoot");
            probe(item, Triggers.CONSUME, "consume");
            probe(item, Triggers.DROP, "drop");
            probe(item, Triggers.EQUIPMENT, "equipment");
            probe(item, Triggers.HOLD, "hold");
            probe(item, Triggers.RELEASE, "release");
            probe(item, Triggers.WEAR, "wear");
            probe(item, Triggers.UNWEAR, "unwear");
            probe(item, Triggers.FISH, "fish");
            probe(item, Triggers.CAST, "cast");
            probe(item, Triggers.REEL_IN, "reel_in");
            probe(item, Triggers.CROUCH, "crouch");
            probe(item, Triggers.SNEAK, "sneak");
            probe(item, Triggers.UNSNEAK, "unsneak");
            probe(item, Triggers.JUMP, "jump");
            probe(item, Triggers.TOTEM, "totem");
        }

        private static <C extends ItemContext> void probe(PaperItemDefinition item, Trigger<C> trigger, String name) {
            item.on(trigger, use -> use.handle(context -> {
                Bukkit.getLogger().info("bitsitemtest trigger " + name + " slot " + context.slot() + " result " + ItemResult.PASS);
                return ItemResult.PASS;
            }));
        }
    }

    public static final class Fields {

        @ItemInfo("field_item")
        public static final PaperItem FIELD = new PaperItem() {
            @Override
            protected void define(PaperItemDefinition item) {
                item.base(Material.PAPER).component(DataComponentTypes.MAX_STACK_SIZE, 8);
            }
        };
    }
}
