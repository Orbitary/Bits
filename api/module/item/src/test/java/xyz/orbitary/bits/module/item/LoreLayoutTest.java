/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.TranslationStore;
import org.junit.jupiter.api.Test;
import xyz.orbitary.bits.wrapper.type.TypeSignature;

import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoreLayoutTest {

    private static final UUID VIEWER = new UUID(0L, 1L);
    private final LoreLayout layout = new LoreLayout();

    @Test
    void valuesSortByLoreOrderThenDefinitionLore() {
        var definition = new Definition()
            .set(value("low", 0), 1)
            .set(value("high", 5), 2)
            .lore(new LoreComponent.Line(Component.text("own")));

        assertEquals(List.of("high 2", "low 1", "own"), lines(definition, Locale.ENGLISH));
    }

    @Test
    void equalLoreOrderKeepsSetOrder() {
        var forward = new Definition().set(value("a", 0), 1).set(value("b", 0), 2);
        var backward = new Definition().set(value("b", 0), 2).set(value("a", 0), 1);

        assertEquals(List.of("a 1", "b 2"), lines(forward, Locale.ENGLISH));
        assertEquals(List.of("b 2", "a 1"), lines(backward, Locale.ENGLISH));
    }

    @Test
    void emptySectionsAreDropped() {
        var definition = new Definition().lore(
            new LoreComponent.Section(Component.text("Empty"), List.of(new LoreComponent.Dynamic(context -> List.of()))),
            new LoreComponent.Section(Component.text("Full"), List.of(new LoreComponent.Line(Component.text("entry"))))
        );

        assertEquals(List.of("Full", "entry"), lines(definition, Locale.ENGLISH));
    }

    @Test
    void nestedDynamicResolvesWithContext() {
        var definition = new Definition().lore(new LoreComponent.Dynamic(context ->
            List.of(new LoreComponent.Dynamic(inner -> List.of(
                new LoreComponent.Line(Component.text("amount " + inner.amount()))
            )))
        ));

        assertEquals(List.of("amount 1"), lines(definition, Locale.ENGLISH));
    }

    @Test
    void iconsFillRowsOfPerLine() {
        var icons = List.of(
            new LoreComponent.Icon(Component.text("a"), Component.text("1")),
            new LoreComponent.Icon(Component.text("b"), Component.text("2")),
            new LoreComponent.Icon(Component.text("c"), Component.text("3")),
            new LoreComponent.Icon(Component.text("d"), Component.text("4")),
            new LoreComponent.Icon(Component.text("e"), Component.text("5"))
        );
        var definition = new Definition().lore(new LoreComponent.Icons(icons, 2));

        assertEquals(List.of("a 1 b 2", "c 3 d 4", "e 5"), lines(definition, Locale.ENGLISH));
    }

    @Test
    void newlinesSplitLines() {
        var definition = new Definition().lore(new LoreComponent.Line(Component.text("first\nsecond")));

        assertEquals(List.of("first", "second"), lines(definition, Locale.ENGLISH));
    }

    @Test
    void unknownItemNoticeNamesTheId() {
        var lines = layout.composeUnknown(Key.key("bits", "gone"), new Context(Locale.ENGLISH, new Definition())).stream()
            .map(LoreLayoutTest::plain)
            .toList();

        assertEquals(List.of("Unknown item bits:gone"), lines);
    }

    @Test
    void localesGiveDifferentLines() {
        var store = TranslationStore.messageFormat(Key.key("bits", "lore_test"));
        store.register("bits.test.greeting", Locale.ENGLISH, new MessageFormat("Hello"));
        store.register("bits.test.greeting", Locale.GERMAN, new MessageFormat("Hallo"));
        var definition = new Definition().lore(new LoreComponent.Line(Component.translatable("bits.test.greeting")));

        GlobalTranslator.translator().addSource(store);
        try {
            assertEquals(List.of("Hello"), lines(definition, Locale.ENGLISH));
            assertEquals(List.of("Hallo"), lines(definition, Locale.GERMAN));
        } finally {
            GlobalTranslator.translator().removeSource(store);
        }
    }

    private List<String> lines(Definition definition, Locale locale) {
        return layout.compose(definition, new Context(locale, definition)).stream().map(LoreLayoutTest::plain).toList();
    }

    private static String plain(Component component) {
        StringBuilder text = new StringBuilder();
        if (component instanceof TextComponent textComponent) {
            text.append(textComponent.content());
        }
        for (Component child : component.children()) {
            text.append(plain(child));
        }
        return text.toString();
    }

    @SuppressWarnings("unchecked")
    private static ItemValue<Integer> value(String name, int loreOrder) {
        return new ItemValue<>(Key.key("bits", name), (TypeSignature<Integer>) TypeSignature.of(Integer.class), 0) {
            @Override
            protected List<LoreComponent> lore(Integer value, LoreContext context) {
                return List.of(new LoreComponent.Line(Component.text(name + " " + value)));
            }

            @Override
            protected int loreOrder() {
                return loreOrder;
            }
        };
    }

    private static final class Definition extends ItemDefinition<Definition> {}

    private record Context(Locale locale, ItemDefinition<?> definition) implements LoreContext {

        @Override
        public UUID viewer() {
            return VIEWER;
        }

        @Override
        public int amount() {
            return 1;
        }

        @Override
        public <T> T get(ItemValue<T> value) {
            return definition.get(value).orElse(value.defaultValue());
        }

        @Override
        public <S> S stack(Class<S> type) {
            throw new UnsupportedOperationException();
        }
    }
}
