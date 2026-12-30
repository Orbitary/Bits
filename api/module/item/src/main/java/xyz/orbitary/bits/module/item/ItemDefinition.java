/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * The description of an item that a platform builds stacks from. A custom item fills it in its {@code define} method.
 *
 * @param <D> the self type of the platform definition
 *
 * @since 0.4.0
 */
public abstract class ItemDefinition<D extends ItemDefinition<D>> {
    private final Map<ItemValue<?>, Object> values = new LinkedHashMap<>();
    private final List<LoreComponent> loreComponents = new ArrayList<>();
    private final List<Handler<?>> handlers = new ArrayList<>();
    private final List<DataStep> dataSteps = new ArrayList<>();
    private @Nullable Component displayName;
    private boolean keepUpToDate = true;
    private boolean alwaysUsable;
    private boolean vanillaRecipesAllowed;

    protected ItemDefinition() {}

    /**
     * @param value the value to set, replacing any inherited one
     * @param data  the value
     * @param <T>   the value type
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final <T> D set(ItemValue<T> value, T data) {
        values.put(value, data);
        return self();
    }

    /**
     * @param value the value to combine with any inherited one through {@link ItemValue}
     * @param data  the value to add
     * @param <T>   the value type
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final <T> D merge(ItemValue<T> value, T data) {
        @Nullable T inherited = current(value);
        values.put(value, inherited == null ? data : value.merge(inherited, data));
        return self();
    }

    /**
     * @param value the value to remove from this definition
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D unset(ItemValue<?> value) {
        values.remove(value);
        return self();
    }

    /**
     * @param value the value to read
     * @param <T>   the value type
     *
     * @return the value set in this definition, if any
     *
     * @since 0.4.0
     */
    public final <T> Optional<T> get(ItemValue<T> value) {
        return Optional.ofNullable(current(value));
    }

    /**
     * @param name the name of the item, which is translated for each viewer
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D name(Component name) {
        displayName = name;
        return self();
    }

    /**
     * Adds lore after the inherited lore.
     *
     * @param components the lore to add
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D lore(LoreComponent... components) {
        return lore(List.of(components));
    }

    /**
     * Adds lore after the inherited lore.
     *
     * @param components the lore to add
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D lore(List<LoreComponent> components) {
        loreComponents.addAll(components);
        return self();
    }

    /**
     * Removes all lore, including the inherited lore.
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D clearLore() {
        loreComponents.clear();
        return self();
    }

    /**
     * Adds a handler for a trigger after the inherited handlers.
     *
     * @param trigger the trigger to handle
     * @param action  the function that builds the action for a use, which is called once per use
     * @param <C>     the context type of the trigger
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final <C extends ItemContext> D on(Trigger<C> trigger, UnaryOperator<Action<C>> action) {
        handlers.add(new Handler<>(trigger, action));
        return self();
    }

    /**
     * Removes every handler that is set for a trigger so far, including the inherited ones.
     *
     * @param trigger the trigger to stop handling
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D off(Trigger<?> trigger) {
        handlers.removeIf(handler -> handler.trigger().key().equals(trigger.key()));
        return self();
    }

    /**
     * Runs a preset of settings on this definition.
     *
     * @param preset the settings to apply
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D apply(Consumer<? super D> preset) {
        preset.accept(self());
        return self();
    }

    /**
     * Adds a step that changes the saved data of a stack that was made with an older version. Steps run in version order.
     *
     * @param version the version that the step brings the data to, starting at 1
     * @param step    the change to the saved data
     *
     * @return this definition
     *
     * @throws IllegalArgumentException when the version is below 1 or already used
     *
     * @since 0.4.0
     */
    public final D dataStep(int version, Consumer<ItemData> step) {
        if (version < 1) throw new IllegalArgumentException("Data step versions start at 1: " + version);
        if (dataSteps.stream().anyMatch(existing -> existing.version() == version)) {
            throw new IllegalArgumentException("Duplicate data step version: " + version);
        }
        dataSteps.add(new DataStep(version, step));
        dataSteps.sort(Comparator.comparingInt(DataStep::version));
        return self();
    }

    /**
     * @param update whether existing stacks follow this definition when it changes, true by default
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D keepUpToDate(boolean update) {
        keepUpToDate = update;
        return self();
    }

    /**
     * Lets the item be used even when a platform would normally refuse, such as blocks, placing, eating and shooting.
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D alwaysUsable() {
        alwaysUsable = true;
        return self();
    }

    /**
     * Lets vanilla recipes accept this item in place of its base item.
     *
     * @return this definition
     *
     * @since 0.4.0
     */
    public final D allowVanillaRecipes() {
        vanillaRecipesAllowed = true;
        return self();
    }

    /**
     * @return the values set on this definition, in insertion order
     *
     * @since 0.4.0
     */
    public Map<ItemValue<?>, Object> values() {
        return Collections.unmodifiableMap(values);
    }

    List<LoreComponent> loreComponents() {
        return Collections.unmodifiableList(loreComponents);
    }

    /**
     * @return the name of the item, or {@code null} when the definition sets none
     *
     * @since 0.4.0
     */
    public @Nullable Component displayName() {
        return displayName;
    }

    List<Handler<?>> handlers() {
        return Collections.unmodifiableList(handlers);
    }

    /**
     * @return the data steps in version order
     *
     * @since 0.4.0
     */
    public List<DataStep> dataSteps() {
        return Collections.unmodifiableList(dataSteps);
    }

    /**
     * @return whether existing stacks follow this definition when it changes
     *
     * @since 0.4.0
     */
    public boolean isKeepUpToDate() {
        return keepUpToDate;
    }

    /**
     * @return whether the item is usable even where a platform would normally refuse it
     *
     * @since 0.4.0
     */
    public boolean isAlwaysUsable() {
        return alwaysUsable;
    }

    /**
     * @return whether vanilla recipes accept this item in place of its base item
     *
     * @since 0.4.0
     */
    public boolean isVanillaRecipesAllowed() {
        return vanillaRecipesAllowed;
    }

    @SuppressWarnings("unchecked")
    private <T> @Nullable T current(ItemValue<T> value) {
        return (T) values.get(value);
    }

    @SuppressWarnings("unchecked")
    private D self() {
        return (D) this;
    }

    record Handler<C extends ItemContext>(Trigger<C> trigger, UnaryOperator<Action<C>> action) {}

    /**
     * A change to the saved data of a stack that was made with an older version.
     *
     * @param version the version that the step brings the data to
     * @param step    the change to the saved data
     *
     * @since 0.4.0
     */
    public record DataStep(int version, Consumer<ItemData> step) {}
}
