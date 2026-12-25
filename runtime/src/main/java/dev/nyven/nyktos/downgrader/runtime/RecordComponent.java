package dev.nyven.nyktos.downgrader.runtime;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Type;

/** Replaces {@code java.lang.reflect.RecordComponent}. */
@ReplacesType("java.lang.reflect.RecordComponent")
public final class RecordComponent {

    private final Field field;

    /** Public because {@link ClassMethods} can be in another package. */
    public RecordComponent(Field field) {
        this.field = field;
    }

    public String getName() {
        return field.getName();
    }

    public Class<?> getType() {
        return field.getType();
    }

    public Type getGenericType() {
        return field.getGenericType();
    }

    public Class<?> getDeclaringRecord() {
        return field.getDeclaringClass();
    }

    public Method getAccessor() {
        try {
            return field.getDeclaringClass().getDeclaredMethod(field.getName());
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    @Override
    public String toString() {
        return field.getType().getTypeName() + " " + field.getName();
    }
}
