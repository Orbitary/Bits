# Custom items

A custom item is a vanilla stack with data, behaviour and a definition. Clients stay vanilla: nothing is added to a registry or a resource pack. Paper and Fabric share one model: `PaperItem` and `FabricItem` with their definitions, triggers and entry points.

> **Status:** experimental. It compiles, and its unit and Fabric game tests pass on 26.4. It has not run on a Paper server, and the snippets are not compile-checked. See [Known gaps](#known-gaps).

## Start

Paper, in `onEnable`:

```java
PaperItems items = new PaperItems("example", new LoreLayout());
items.registry().scan("com.example.items");
items.startup();
items.give(player, items.stack(Banana.class));
```

Fabric: create `FabricItems` the same way in the mod initialiser and scan. Its stacks are built once the server starts, so `items.stack(...)` throws before that.

A bare `@ItemInfo("banana")` becomes `example:banana`; a full key is used as it is.

## One plain item

```java
@ItemInfo("banana")
public final class Banana extends PaperItem {
    @Override
    protected void define(PaperItemDefinition item) {
        item.base(Material.YELLOW_DYE).component(DataComponentTypes.MAX_STACK_SIZE, 16)
          .set(ItemValues.COOLDOWN, Duration.ofSeconds(2))
          .on(PaperTriggers.RIGHT_CLICK, use -> use.cooldown().consume(1).run(ctx -> ctx.player().sendActionBar(Component.text("Yum"))));
    }
}
```

`cooldown()` fails while the cooldown is busy and reserves it at once. `consume(1)` takes the item only when the chain ends well.

## One template with two children

A template holds what its children share. Each child sets only what differs.

```java
public abstract class Rune extends PaperItem {
    @Override
    protected void define(PaperItemDefinition item) {
        item.base(Material.PAPER).component(DataComponentTypes.MAX_STACK_SIZE, 4)
          .on(PaperTriggers.RIGHT_CLICK, use -> use.cooldown().run(this::activate));
    }

    protected abstract void activate(PaperTriggers.ClickContext ctx);
}

@ItemInfo("rune_speed")
public final class SpeedRune extends Rune {
    @Override
    protected void define(PaperItemDefinition item) {
        super.define(item);
        item.set(ItemValues.COOLDOWN, Duration.ofSeconds(10));
    }

    @Override
    protected void activate(PaperTriggers.ClickContext ctx) {
        ctx.player().sendActionBar(Component.text("Speed"));
    }
}
```

`HasteRune` is written the same way with its own cooldown and effect. A child that overrides `define` must call `super.define(item)`, and the registry logs a warning when it does not. `on` adds handlers after the inherited ones, `set` replaces a value, and `off(trigger)` removes inherited handlers.

## One field-declared item

When a class would only hold values, declare a static field and read it with `items.stack(Tokens.TOKEN)`:

```java
public final class Tokens {
    @ItemInfo("token")
    public static final PaperItem TOKEN = new PaperItem() {
        @Override
        protected void define(PaperItemDefinition item) {
            item.base(Material.GOLD_NUGGET).component(DataComponentTypes.MAX_STACK_SIZE, 8);
        }
    };
}
```

## Lore

Lore is a list of parts, built for each viewer. It is never saved on the stack.

```java
item.lore(
  new LoreComponent.Line(Component.translatable("example.banana.lore")),
  new LoreComponent.Section(Component.text("Stats"), List.of(
    new LoreComponent.Icons(List.of(new LoreComponent.Icon(Component.text("HP"), Component.text("4"))), 2))),
  new LoreComponent.Dynamic(ctx -> List.of(new LoreComponent.Line(Component.text("Stack: " + ctx.amount()))))
);
```

- `Section` is left out when empty. `Dynamic` resolves for each viewer.
- Translatable text uses `GlobalTranslator` for the viewer's locale, so a translation source must be registered.
- Order: header, value lore by `loreOrder()` (high first), then the definition's own lore.

## State

```java
@ItemInfo("charger")
public final class Charger extends PaperItem {
    private final PlayerState<Integer> charges = playerState(() -> 0);

    @Override
    protected void define(PaperItemDefinition item) {
        item.base(Material.BLAZE_ROD).on(PaperTriggers.RIGHT_CLICK, use -> use.run(ctx -> charges.set(ctx, charges.get(ctx) + 1)));
    }
}
```

- `playerState(initial)` holds one value per player, cleared on quit and on `refresh()`. `heldState(initial, onEnd)` holds one value per player and slot, for things such as a running task, and `onEnd` runs once when it ends.
- A value saved on the stack wins over the definition. Declare it with `public static final ItemValue<Integer> CHARGE = ItemValue.of(Key.key("example", "charge"), Integer.class, 0);`, then read it with `items.value(stack, CHARGE)` and save with `items.value(stack, CHARGE, 5)`.

## Versioning

Stacks follow their definition through a hash of the built stack, so a changed component updates them when a player receives them. A changed saved value needs a numbered step:

```java
item.dataStep(1, data -> data.put(Key.key("example", "charge"), "0"));
```

- Steps run in version order for older stacks. Each version is used once and starts at 1.
- Updates keep the count, saved data, damage, custom name, enchantments (highest level wins) and `keep(...)` components. An unknown ID is left alone and cannot be used.
- `replacedBy(oldId, newId)` renames an ID. `keepUpToDate(false)` opts an item out.

## Triggers and results

Clicks use typed triggers (`PaperTriggers` or `FabricTriggers`, including `ATTACK`). Other kinds use the neutral `Triggers` constants with `ItemContext`, such as `DROP`, `SHOOT`, `CONSUME`, `HOLD` and `SNEAK`. Handlers of a trigger run first, then those of its parents. Each returns a result:

- `PASS`: the next handler runs, and vanilla continues.
- `SUCCESS` or `FAIL`: stops the dispatch and blocks vanilla. A click with `SUCCESS` swings the hand. An exception counts as `FAIL` and is logged.

A trigger with `claimsVanilla` (`DROP`, `SHOOT`) blocks vanilla whenever a handler exists, even when all handlers pass.

## Known gaps

- Not run on a Paper server, including the `/bitsitemtest` plugin.
- `scan` finds only public classes and public static fields.
- A value typed by a generic `TypeSignature`, such as a list of durations, reads its elements untyped.
- Fabric compiles on 26.3 and 26.4 only; 26.1 and 26.2 do not compile. Not published, and not in the README's Gradle coordinates yet.
- Paper replaces the final `ServerPlayer.containerSynchronizer` by reflection. This is untested on a server.
- Villager offers, items in bundles and shulker tooltips, and chat hover text show the base name.
- `ATTACK` fires only for direct hits. Sweep and thorns damage do not trigger it.
- A plugin that dispatches `RIGHT_CLICK_ENTITY` and `CLICKED` itself must call `entityClicks(false)` before startup.
