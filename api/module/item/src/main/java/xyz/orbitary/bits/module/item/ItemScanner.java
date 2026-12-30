/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.module.item;

import xyz.orbitary.bits.log.Logger;
import xyz.orbitary.bits.util.reflection.ReflectionException;
import xyz.orbitary.bits.util.reflection.ReflectionUtils;
import xyz.orbitary.bits.util.reflection.ScannerFlags;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

final class ItemScanner {
    private static final ScannerFlags FLAGS = ScannerFlags.DEFAULT.withInnerClasses();

    private ItemScanner() {}

    static <D extends ItemDefinition<D>> void scan(ItemRegistry<D> registry, String packageName) {
        for (Class<?> type : ReflectionUtils.Scanner.tryGetAnnotatedClasses(packageName, ItemInfo.class, FLAGS)) {
            String source = type.getName();
            try {
                registry.add(registry.key(type.getAnnotation(ItemInfo.class).value()), instantiate(type), source, true);
            } catch (ReflectionException | RuntimeException e) {
                registry.fail(source, e);
            }
        }
        for (Field field : ReflectionUtils.Scanner.tryGetAnnotatedFields(packageName, ItemInfo.class, FLAGS)) {
            String source = field.getDeclaringClass().getName() + "#" + field.getName();
            try {
                registry.add(registry.key(field.getAnnotation(ItemInfo.class).value()), fieldItem(field), source, false);
            } catch (ReflectionException | RuntimeException e) {
                registry.fail(source, e);
            }
        }
    }

    static void checkDefine(Class<?> type, String source) {
        for (Class<?> child = type; child != null && child != CustomItem.class; child = child.getSuperclass()) {
            if (!declaresDefine(child) || !overridesAbove(child) || callsSuperDefine(child)) continue;
            Logger.warn("Custom item " + source + ": " + child.getName() + " overrides define without calling super.define, but a superclass also overrides it");
        }
    }

    @SuppressWarnings("unchecked")
    private static <D extends ItemDefinition<D>> CustomItem<D> instantiate(Class<?> type) throws ReflectionException {
        if (!CustomItem.class.isAssignableFrom(type)) throw new IllegalArgumentException(type.getName() + " is not a CustomItem");
        return (CustomItem<D>) ReflectionUtils.Instance.create(type);
    }

    @SuppressWarnings("unchecked")
    private static <D extends ItemDefinition<D>> CustomItem<D> fieldItem(Field field) throws ReflectionException {
        if (!Modifier.isStatic(field.getModifiers())) throw new IllegalArgumentException("Item field must be static: " + field);
        Object value;
        try {
            value = field.get(null);
        } catch (IllegalAccessException e) {
            throw new ReflectionException("Cannot read item field " + field, e);
        }
        if (!(value instanceof CustomItem<?> item)) throw new IllegalArgumentException("Item field does not hold a CustomItem: " + field);
        return (CustomItem<D>) item;
    }

    private static boolean declaresDefine(Class<?> type) {
        for (Method method : type.getDeclaredMethods()) {
            if (method.getName().equals("define") && !method.isBridge() && !method.isSynthetic() && !Modifier.isAbstract(method.getModifiers())) {
                return true;
            }
        }
        return false;
    }

    private static boolean overridesAbove(Class<?> type) {
        for (Class<?> parent = type.getSuperclass(); parent != null && parent != CustomItem.class; parent = parent.getSuperclass()) {
            if (declaresDefine(parent)) return true;
        }
        return false;
    }

    private static boolean callsSuperDefine(Class<?> type) {
        String resource = "/" + type.getName().replace('.', '/') + ".class";
        try (InputStream stream = type.getResourceAsStream(resource)) {
            if (stream == null) throw new IOException("Class file not found: " + resource);
            ClassModel model = ClassFile.of().parse(stream.readAllBytes());
            return model.methods().stream()
              .flatMap(method -> method.code().stream())
              .flatMap(code -> code.elementList().stream())
              .anyMatch(element -> element instanceof InvokeInstruction invoke
                                   && invoke.opcode() == Opcode.INVOKESPECIAL
                                   && invoke.name().equalsString("define"));
        } catch (IOException | RuntimeException e) {
            Logger.exception("Cannot read the bytecode of " + type.getName() + " to check its define", e);
            return true;
        }
    }
}
