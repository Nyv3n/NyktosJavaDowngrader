package dev.nyven.nyktos.downgrader.runtime;

import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.SplittableRandom;

/** Replacements for {@link Collections}. */
@Replaces("java.util.Collections")
public final class CollectionsMethods {

    private CollectionsMethods() {
    }

    public static void shuffle(List<?> list, Object randomGenerator) {
        for (int i = list.size(); i > 1; i--) {
            Collections.swap(list, i - 1, nextInt(randomGenerator, i));
        }
    }

    private static int nextInt(Object generator, int bound) {
        if (generator instanceof Random || generator instanceof SplittableRandom) {
            return RandomGeneratorMethods.nextInt(generator, bound);
        }
        try { // since Java 17 there are others
            return (int) Class.forName("java.util.random.RandomGenerator").getMethod("nextInt", int.class)
                    .invoke(generator, bound);
        } catch (InvocationTargetException e) {
            throw Unchecked.<RuntimeException>rethrow(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(String.valueOf(generator), e);
        }
    }

    @Difference("addFirst and addLast are not supported on the result.")
    public static <E> Set<E> newSequencedSetFromMap(Map<E, Boolean> map) {
        return Collections.newSetFromMap(map);
    }

    public static <E> Collection<E> unmodifiableSequencedCollection(Collection<? extends E> collection) {
        return collection instanceof List ? Collections.unmodifiableList((List<? extends E>) collection)
                : Collections.unmodifiableCollection(collection);
    }

    public static <E> Set<E> unmodifiableSequencedSet(Set<? extends E> set) {
        return Collections.unmodifiableSet(set);
    }

    public static <K, V> Map<K, V> unmodifiableSequencedMap(Map<? extends K, ? extends V> map) {
        return Collections.unmodifiableMap(map);
    }
}
