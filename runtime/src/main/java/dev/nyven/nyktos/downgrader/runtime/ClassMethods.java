package dev.nyven.nyktos.downgrader.runtime;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Replacements for {@link Class}.
 *
 * <p>The downgrader stores what it removes from a class in a constant of that class: the names of the
 * record components, or the names of the permitted subclasses, separated by commas.
 */
@Replaces("java.lang.Class")
public final class ClassMethods {

    static final String RECORD_FACTS = "$nyktos$record";
    static final String SEALED_FACTS = "$nyktos$sealed";

    private ClassMethods() {
    }

    public static boolean isRecord(Class<?> self) {
        Class<?> parent = self.getSuperclass();
        return parent != null && parent.getName().equals("java.lang.Record")
                || !self.isInterface() && facts(self, RECORD_FACTS) != null;
    }

    public static RecordComponent[] getRecordComponents(Class<?> self) {
        if (!isRecord(self)) {
            return null;
        }
        List<RecordComponent> components = new ArrayList<>();
        for (Field field : self.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
                components.add(new RecordComponent(field));
            }
        }
        return components.toArray(new RecordComponent[0]);
    }

    public static boolean isSealed(Class<?> self) {
        return facts(self, SEALED_FACTS) != null;
    }

    public static Class<?>[] getPermittedSubclasses(Class<?> self) {
        String facts = facts(self, SEALED_FACTS);
        if (facts == null) {
            return null;
        }
        List<Class<?>> classes = new ArrayList<>();
        for (String name : facts.split(",")) {
            try {
                classes.add(Class.forName(name, false, self.getClassLoader()));
            } catch (ClassNotFoundException e) {
                // The original leaves out classes that cannot be found, too.
            }
        }
        return classes.toArray(new Class<?>[0]);
    }

    public static String getPackageName(Class<?> self) {
        Class<?> type = self;
        while (type.isArray()) {
            type = type.getComponentType();
        }
        if (type.isPrimitive()) {
            return "java.lang";
        }
        int end = type.getName().lastIndexOf('.');
        return end < 0 ? "" : type.getName().substring(0, end);
    }

    public static Class<?> arrayType(Class<?> self) {
        try {
            return Array.newInstance(self, 0).getClass();
        } catch (IllegalArgumentException e) {
            throw new UnsupportedOperationException(e);
        }
    }

    public static Class<?> componentType(Class<?> self) {
        return self.getComponentType();
    }

    public static String descriptorString(Class<?> self) {
        if (self.isPrimitive()) {
            return self == void.class ? "V" : Array.newInstance(self, 0).getClass().getName().substring(1);
        }
        String name = self.getName().replace('.', '/');
        return self.isArray() ? name : 'L' + name + ';';
    }

    private static String facts(Class<?> type, String name) {
        if (type.isPrimitive() || type.isArray()) {
            return null;
        }
        try {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return (String) field.get(null);
        } catch (NoSuchFieldException e) {
            return null;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
