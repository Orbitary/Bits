/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import net.kyori.adventure.key.Key;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xyz.orbitary.bits.log.Logger;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemRegistryTest {
    private static final String PACKAGE = ItemRegistryTest.class.getPackageName();
    private static final String NAMESPACE = "testns";
    private static final List<String> SCAN_WARNINGS = new ArrayList<>();
    private static final List<Throwable> SCAN_EXCEPTIONS = new ArrayList<>();
    private static ItemRegistry<TestDefinition> scanned;

    private final List<String> warnings = new ArrayList<>();
    private final List<Throwable> exceptions = new ArrayList<>();

    @BeforeAll
    static void scanOnce() {
        installLogger(SCAN_WARNINGS, SCAN_EXCEPTIONS);
        scanned = new ItemRegistry<>(NAMESPACE);
        scanned.scan(PACKAGE);
    }

    @BeforeEach
    void installTestLogger() {
        installLogger(warnings, exceptions);
    }

    private static void installLogger(List<String> warnings, List<Throwable> exceptions) {
        new Logger(Logger.LogFlags.defaultFlags()) {
            @Override
            public org.slf4j.Logger slf4j() {
                return org.slf4j.helpers.NOPLogger.NOP_LOGGER;
            }

            @Override
            protected void debugInternal(String msg) {}

            @Override
            protected void successInternal(String msg) {}

            @Override
            protected void infoInternal(String msg) {}

            @Override
            protected void warningInternal(String msg) {
                warnings.add(msg);
            }

            @Override
            protected void errorInternal(String msg) {}

            @Override
            protected void exceptionInternal(String msg, Throwable throwable) {
                exceptions.add(throwable);
            }
        }.set();
    }

    @Test
    void scansAnnotatedClassWithBareAndExplicitIds() {
        ItemRegistry<TestDefinition> registry = scanned;

        CustomItem<TestDefinition> solo = registry.item(Key.key(NAMESPACE, "solo")).orElseThrow();
        assertSame(solo, registry.item(Solo.class).orElseThrow());
        assertTrue(registry.item(Key.key("other", "explicit")).isPresent());
        assertTrue(registry.item(Explicit.class).isPresent());
    }

    @Test
    void registersEveryFieldOfOneTemplateClass() {
        ItemRegistry<TestDefinition> registry = scanned;

        assertSame(Hats.CROWN, registry.item(Key.key(NAMESPACE, "hat_crown")).orElseThrow());
        assertSame(Hats.CAP, registry.item(Key.key(NAMESPACE, "hat_cap")).orElseThrow());
        assertFalse(registry.item(Hat.class).isPresent());
    }

    @Test
    void duplicateIdKeepsOneAndLogsBothClasses() {
        ItemRegistry<TestDefinition> registry = scanned;

        assertEquals(5, registry.items().size());
        assertTrue(SCAN_WARNINGS.stream().anyMatch(warning -> warning.contains(DupA.class.getName()) && warning.contains(DupB.class.getName())));
    }

    @Test
    void constructorThatThrowsIsLoggedAndSkipped() {
        ItemRegistry<TestDefinition> registry = scanned;

        assertFalse(registry.item(Key.key(NAMESPACE, "broken")).isPresent());
        assertTrue(registry.item(Key.key(NAMESPACE, "solo")).isPresent());
        assertEquals(1, registry.failures().size());
        assertEquals(Broken.class.getName(), registry.failures().getFirst().source());
        assertEquals("broken", java.util.Objects.requireNonNull(registry.failures().getFirst().cause().getCause()).getMessage());
        assertEquals(1, SCAN_EXCEPTIONS.size());
    }

    @Test
    void manualDuplicateKeepsTheFirstItem() {
        ItemRegistry<TestDefinition> registry = new ItemRegistry<>(NAMESPACE);
        Key id = Key.key(NAMESPACE, "hat");
        Hat first = new Hat();

        registry.register(id, first);
        registry.register(id, new Hat());

        assertSame(first, registry.item(id).orElseThrow());
        assertEquals(1, registry.items().size());
    }

    @Test
    void replacedByChainResolvesToTheEnd() {
        ItemRegistry<TestDefinition> registry = new ItemRegistry<>(NAMESPACE);
        Key a = Key.key(NAMESPACE, "a");
        Key b = Key.key(NAMESPACE, "b");
        Key c = Key.key(NAMESPACE, "c");

        registry.replacedBy(a, b);
        registry.replacedBy(b, c);

        assertEquals(c, registry.resolve(a));
        assertEquals(c, registry.resolve(b));
        assertEquals(c, registry.resolve(c));
    }

    @Test
    void replacedByCycleIsRejected() {
        ItemRegistry<TestDefinition> registry = new ItemRegistry<>(NAMESPACE);
        Key a = Key.key(NAMESPACE, "a");
        Key b = Key.key(NAMESPACE, "b");
        Key c = Key.key(NAMESPACE, "c");
        registry.replacedBy(a, b);
        registry.replacedBy(b, c);

        assertThrows(IllegalArgumentException.class, () -> registry.replacedBy(c, a));
        assertThrows(IllegalArgumentException.class, () -> registry.replacedBy(c, c));
        assertEquals(c, registry.resolve(a));
        assertEquals(c, registry.resolve(c));
    }

    @Test
    void forgetfulOverrideOfDefineIsWarned() {
        ItemRegistry<TestDefinition> registry = new ItemRegistry<>(NAMESPACE);

        registry.register(Key.key(NAMESPACE, "careful"), new Careful());
        assertTrue(warnings.isEmpty());

        registry.register(Key.key(NAMESPACE, "forgetful"), new Forgetful());
        assertTrue(warnings.stream().anyMatch(warning -> warning.contains(Forgetful.class.getName()) && warning.contains("super.define")));
    }

    public static final class TestDefinition extends ItemDefinition<TestDefinition> {}

    @ItemInfo("solo")
    public static final class Solo extends CustomItem<TestDefinition> {
        private Solo() {}

        @Override
        protected void define(TestDefinition item) {}
    }

    @ItemInfo("other:explicit")
    public static final class Explicit extends CustomItem<TestDefinition> {
        @Override
        protected void define(TestDefinition item) {}
    }

    @ItemInfo("dup")
    public static final class DupA extends CustomItem<TestDefinition> {
        @Override
        protected void define(TestDefinition item) {}
    }

    @ItemInfo("dup")
    public static final class DupB extends CustomItem<TestDefinition> {
        @Override
        protected void define(TestDefinition item) {}
    }

    @ItemInfo("broken")
    public static final class Broken extends CustomItem<TestDefinition> {
        Broken() {
            throw new IllegalStateException("broken");
        }

        @Override
        protected void define(TestDefinition item) {}
    }

    public static final class Hat extends CustomItem<TestDefinition> {
        @Override
        protected void define(TestDefinition item) {}
    }

    public static final class Hats {
        @ItemInfo("hat_crown")
        public static final Hat CROWN = new Hat();

        @ItemInfo("hat_cap")
        public static final Hat CAP = new Hat();
    }

    public abstract static class Template extends CustomItem<TestDefinition> {
        @Override
        protected void define(TestDefinition item) {}
    }

    public static final class Forgetful extends Template {
        @Override
        protected void define(TestDefinition item) {}
    }

    public static final class Careful extends Template {
        @Override
        protected void define(TestDefinition item) {
            super.define(item);
        }
    }
}
