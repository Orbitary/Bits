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
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.translation.GlobalTranslator;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Turns an item definition into lines for one viewer. Subclasses restyle one kind of lore by overriding its method.
 * <p>
 * The lore order is the header, the value lore by {@link ItemValue#loreOrder} from high to low, and then the
 * definition's own lore.
 *
 * @since 0.4.0
 */
public class LoreLayout {

    /**
     * @param definition the definition to show
     * @param context    the viewer and the stack
     *
     * @return the lines of lore for the definition
     *
     * @since 0.4.0
     */
    public final List<Component> compose(ItemDefinition<?> definition, LoreContext context) {
        List<LoreComponent> components = new ArrayList<>(header(definition, context));
        components.addAll(valueLore(definition, context));
        components.addAll(definition.loreComponents());
        return lines(components, context);
    }

    /**
     * @param id      the ID that has no definition
     * @param context the viewer and the stack
     *
     * @return the lines of lore that say the item is unknown
     *
     * @since 0.4.0
     */
    public final List<Component> composeUnknown(Key id, LoreContext context) {
        return lines(unknown(id, context), context);
    }

    /**
     * @param definition the definition to show
     * @param context    the viewer and the stack
     *
     * @return the lore before the value lore, empty by default
     *
     * @since 0.4.0
     */
    protected List<LoreComponent> header(ItemDefinition<?> definition, LoreContext context) {
        return List.of();
    }

    /**
     * @param id      the ID that has no definition
     * @param context the viewer and the stack
     *
     * @return the lore that says the item is unknown
     *
     * @since 0.4.0
     */
    protected List<LoreComponent> unknown(Key id, LoreContext context) {
        return List.of(new LoreComponent.Line(Component.text("Unknown item " + id.asString(), NamedTextColor.RED)));
    }

    /**
     * @param definition the definition to show
     * @param context    the viewer and the stack
     *
     * @return the translated name, or an empty component when the definition has none
     *
     * @since 0.4.0
     */
    public Component name(ItemDefinition<?> definition, LoreContext context) {
        @Nullable Component name = definition.displayName();
        return translate(name == null ? Component.empty() : name, context);
    }

    /**
     * @param component the text to translate
     * @param context   the viewer and the stack
     *
     * @return the text in the viewer's language, when a translation source knows its keys
     *
     * @since 0.4.0
     */
    protected Component translate(Component component, LoreContext context) {
        return GlobalTranslator.render(component, context.locale());
    }

    /**
     * @param viewer the viewer of the stack
     * @param locale the language of the viewer
     *
     * @return the key that decides when a shown stack is stale, the locale by default
     *
     * @since 0.4.0
     */
    public Object viewerKey(UUID viewer, Locale locale) {
        return locale;
    }

    /**
     * @param line    the line to show
     * @param context the viewer and the stack
     *
     * @return the lines to add
     *
     * @since 0.4.0
     */
    protected List<Component> line(LoreComponent.Line line, LoreContext context) {
        return split(text(line.text(), context));
    }

    /**
     * @param section the section to show
     * @param body    the lines of the section's children
     * @param context the viewer and the stack
     *
     * @return the title and the body, or nothing when the body is empty
     *
     * @since 0.4.0
     */
    protected List<Component> section(LoreComponent.Section section, List<Component> body, LoreContext context) {
        if (body.isEmpty()) return List.of();
        List<Component> lines = new ArrayList<>();
        lines.add(text(section.title(), context));
        lines.addAll(body);
        return lines;
    }

    /**
     * @param icons   the icons to show
     * @param context the viewer and the stack
     *
     * @return one line per group of icons
     *
     * @since 0.4.0
     */
    protected List<Component> icons(LoreComponent.Icons icons, LoreContext context) {
        List<Component> lines = new ArrayList<>();
        for (int start = 0; start < icons.icons().size(); start += icons.perLine()) {
            var line = Component.text();
            var row = icons.icons().subList(start, Math.min(start + icons.perLine(), icons.icons().size()));
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) line.appendSpace();
                line.append(text(row.get(i).icon(), context)).appendSpace().append(text(row.get(i).value(), context));
            }
            lines.add(line.build().decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }
        return lines;
    }

    private List<LoreComponent> valueLore(ItemDefinition<?> definition, LoreContext context) {
        List<ItemValue<?>> values = new ArrayList<>(definition.values().keySet());
        values.sort(Comparator.comparingInt((ItemValue<?> value) -> value.loreOrder()).reversed());
        List<LoreComponent> components = new ArrayList<>();
        for (ItemValue<?> value : values) {
            components.addAll(loreOf(value, context));
        }
        return components;
    }

    private <T> List<LoreComponent> loreOf(ItemValue<T> value, LoreContext context) {
        return value.lore(context.get(value), context);
    }

    private List<Component> lines(List<? extends LoreComponent> components, LoreContext context) {
        List<Component> rendered = new ArrayList<>();
        for (LoreComponent component : components) {
            rendered.addAll(switch (component) {
                case LoreComponent.Line line -> line(line, context);
                case LoreComponent.Spacer _ -> List.of(Component.empty());
                case LoreComponent.Section section -> section(section, lines(section.children(), context), context);
                case LoreComponent.Icons icons -> icons(icons, context);
                case LoreComponent.Dynamic dynamic -> lines(dynamic.resolver().apply(context), context);
            });
        }
        return rendered;
    }

    private Component text(Component component, LoreContext context) {
        return translate(component, context).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private List<Component> split(Component component) {
        List<Component> lines = new ArrayList<>();
        List<Component> parts = new ArrayList<>();
        for (Component node : flatten(component, Style.empty())) {
            if (!(node instanceof TextComponent textNode)) {
                parts.add(node);
                continue;
            }
            String[] pieces = textNode.content().split("\n", -1);
            for (int i = 0; i < pieces.length; i++) {
                if (i > 0) {
                    lines.add(Component.textOfChildren(parts.toArray(Component[]::new)));
                    parts.clear();
                }
                if (!pieces[i].isEmpty()) parts.add(textNode.content(pieces[i]));
            }
        }
        lines.add(Component.textOfChildren(parts.toArray(Component[]::new)));
        return lines;
    }

    private List<Component> flatten(Component component, Style inherited) {
        Component styled = component.applyFallbackStyle(inherited);
        List<Component> nodes = new ArrayList<>();
        nodes.add(styled.children(List.of()));
        for (Component child : component.children()) {
            nodes.addAll(flatten(child, styled.style()));
        }
        return nodes;
    }
}
