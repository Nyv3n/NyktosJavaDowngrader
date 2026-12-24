package dev.nyven.nyktos.downgrader.runtime;

import java.time.Clock;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.SplittableRandom;

/**
 * Type checks for interfaces and classes that existing JDK classes got later. In signatures the
 * downgrader replaces these types by an older one, so {@code instanceof} needs a method.
 */
public final class ErasedTypes {

    private ErasedTypes() {
    }

    public static boolean isRecord(Object object) {
        return object != null && ClassMethods.isRecord(object.getClass());
    }

    public static boolean isSequencedCollection(Object object) {
        return object instanceof List || object instanceof Deque || isSequencedSet(object)
                || object instanceof ReversedCollection;
    }

    public static boolean isSequencedSet(Object object) {
        return object instanceof LinkedHashSet || object instanceof SortedSet || object instanceof ReversedSet;
    }

    public static boolean isSequencedMap(Object object) {
        return object instanceof LinkedHashMap || object instanceof SortedMap || object instanceof ReversedMap;
    }

    public static boolean isRandomGenerator(Object object) {
        return object instanceof Random || object instanceof SplittableRandom;
    }

    public static boolean isInstantSource(Object object) {
        return object instanceof Clock;
    }

    public static Object castRecord(Object object) {
        return check(object, object == null || isRecord(object), "java.lang.Record");
    }

    public static Object castRandomGenerator(Object object) {
        return check(object, object == null || isRandomGenerator(object), "java.util.random.RandomGenerator");
    }

    public static Object castInstantSource(Object object) {
        return check(object, object == null || isInstantSource(object), "java.time.InstantSource");
    }

    private static Object check(Object object, boolean valid, String type) {
        if (!valid) {
            throw new ClassCastException("class " + object.getClass().getName() + " cannot be cast to class " + type);
        }
        return object;
    }
}
