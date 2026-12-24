package dev.nyven.nyktos.downgrader.runtime;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Replacements for {@link Collectors}. */
@Replaces("java.util.stream.Collectors")
public final class CollectorsMethods {

    private CollectorsMethods() {
    }

    public static <T, A, R> Collector<T, ?, R> filtering(Predicate<? super T> predicate,
                                                         Collector<? super T, A, R> downstream) {
        BiConsumer<A, ? super T> accumulator = downstream.accumulator();
        return withAccumulator(downstream, (container, element) -> {
            if (predicate.test(element)) {
                accumulator.accept(container, element);
            }
        });
    }

    public static <T, U, A, R> Collector<T, ?, R> flatMapping(
            Function<? super T, ? extends Stream<? extends U>> mapper, Collector<? super U, A, R> downstream) {
        BiConsumer<A, ? super U> accumulator = downstream.accumulator();
        return withAccumulator(downstream, (container, element) -> {
            try (Stream<? extends U> results = mapper.apply(element)) {
                if (results != null) {
                    results.sequential().forEach(result -> accumulator.accept(container, result));
                }
            }
        });
    }

    public static <T> Collector<T, ?, List<T>> toUnmodifiableList() {
        return Collectors.collectingAndThen(Collectors.toList(), ListMethods::copyOf);
    }

    public static <T> Collector<T, ?, Set<T>> toUnmodifiableSet() {
        return Collectors.collectingAndThen(Collectors.toSet(), SetMethods::copyOf);
    }

    public static <T, K, V> Collector<T, ?, Map<K, V>> toUnmodifiableMap(
            Function<? super T, ? extends K> keys, Function<? super T, ? extends V> values) {
        Objects.requireNonNull(keys, "keyMapper");
        Objects.requireNonNull(values, "valueMapper");
        return Collectors.collectingAndThen(Collectors.toMap(keys, values), MapMethods::copyOf);
    }

    public static <T, K, V> Collector<T, ?, Map<K, V>> toUnmodifiableMap(
            Function<? super T, ? extends K> keys, Function<? super T, ? extends V> values,
            BinaryOperator<V> merge) {
        Objects.requireNonNull(keys, "keyMapper");
        Objects.requireNonNull(values, "valueMapper");
        Objects.requireNonNull(merge, "mergeFunction");
        return Collectors.collectingAndThen(Collectors.toMap(keys, values, merge, HashMap::new), MapMethods::copyOf);
    }

    public static <T, R1, R2, R> Collector<T, ?, R> teeing(Collector<? super T, ?, R1> first,
                                                            Collector<? super T, ?, R2> second,
                                                            BiFunction<? super R1, ? super R2, R> merger) {
        Objects.requireNonNull(merger, "merger");
        return tee(first, second, merger);
    }

    private static <T, A, B, R1, R2, R> Collector<T, ?, R> tee(Collector<? super T, A, R1> first,
                                                               Collector<? super T, B, R2> second,
                                                               BiFunction<? super R1, ? super R2, R> merger) {
        Supplier<A> firstSupplier = first.supplier();
        Supplier<B> secondSupplier = second.supplier();
        BiConsumer<A, ? super T> firstAccumulator = first.accumulator();
        BiConsumer<B, ? super T> secondAccumulator = second.accumulator();
        BinaryOperator<A> firstCombiner = first.combiner();
        BinaryOperator<B> secondCombiner = second.combiner();
        return Collector.of(
                () -> new Pair<>(firstSupplier.get(), secondSupplier.get()),
                (Pair<A, B> pair, T element) -> {
                    firstAccumulator.accept(pair.first, element);
                    secondAccumulator.accept(pair.second, element);
                },
                (left, right) -> new Pair<>(firstCombiner.apply(left.first, right.first),
                        secondCombiner.apply(left.second, right.second)),
                pair -> merger.apply(first.finisher().apply(pair.first), second.finisher().apply(pair.second)));
    }

    private static <T, A, R> Collector<T, ?, R> withAccumulator(Collector<?, A, R> collector,
                                                                BiConsumer<A, T> accumulator) {
        return Collector.of(collector.supplier(), accumulator, collector.combiner(), collector.finisher(),
                collector.characteristics().toArray(new Collector.Characteristics[0]));
    }

    private static final class Pair<A, B> {
        private final A first;
        private final B second;

        Pair(A first, B second) {
            this.first = first;
            this.second = second;
        }
    }
}
