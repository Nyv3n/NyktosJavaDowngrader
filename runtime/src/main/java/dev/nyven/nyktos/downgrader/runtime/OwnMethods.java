package dev.nyven.nyktos.downgrader.runtime;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Finds methods that a class outside the JDK declares itself. They take precedence over the replacement. */
public final class OwnMethods {

    private static final ClassValue<Map<String, Optional<Method>>> CACHE =
            new ClassValue<Map<String, Optional<Method>>>() {
                @Override
                protected Map<String, Optional<Method>> computeValue(Class<?> type) {
                    return new ConcurrentHashMap<>();
                }
            };

    private OwnMethods() {
    }

    /** Finds a method by name and parameter descriptors. Returns {@code null} if there is none. */
    public static Method find(Object self, String key) {
        Class<?> type = self.getClass();
        if (type.getClassLoader() == null) {
            return null;
        }
        Map<String, Optional<Method>> methods = CACHE.get(type);
        Optional<Method> method = methods.get(key);
        if (method == null) {
            method = search(type, key);
            methods.put(key, method);
        }
        return method.orElse(null);
    }

    /** Calls a method and rethrows its exceptions. */
    public static Object invoke(Method method, Object self, Object[] arguments) {
        try {
            return method.invoke(self, arguments);
        } catch (InvocationTargetException e) {
            throw Unchecked.<RuntimeException>rethrow(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Optional<Method> search(Class<?> type, String key) {
        for (Method method : type.getMethods()) {
            if (method.getDeclaringClass().getClassLoader() != null
                    && (method.getModifiers() & (Modifier.ABSTRACT | Modifier.STATIC)) == 0
                    && key(method).equals(key)) {
                method.setAccessible(true);
                return Optional.of(method);
            }
        }
        return Optional.empty();
    }

    private static String key(Method method) {
        StringBuilder key = new StringBuilder(method.getName()).append('(');
        for (Class<?> parameter : method.getParameterTypes()) {
            key.append(ClassMethods.descriptorString(parameter));
        }
        return key.append(')').toString();
    }
}
