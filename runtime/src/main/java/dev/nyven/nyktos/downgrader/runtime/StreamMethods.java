package dev.nyven.nyktos.downgrader.runtime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Spliterator;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/** Replacements for {@link Stream}. */
@Replaces("java.util.stream.Stream")
public final class StreamMethods {

    private StreamMethods() {
    }

    @SuppressWarnings("unchecked")
    public static <T> List<T> toList(Stream<T> self) {
        return (List<T>) Collections.unmodifiableList(new ArrayList<>(Arrays.asList(self.toArray())));
    }

    public static <T> Stream<T> ofNullable(T element) {
        return element == null ? Stream.empty() : Stream.of(element);
    }

    @Difference("The rest of a parallel stream runs in one thread.")
    public static <T> Stream<T> takeWhile(Stream<T> self, Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate);
        return StreamSupport.stream(new Prefix<>(self.spliterator(), predicate, true), false).onClose(self::close);
    }

    @Difference("The rest of a parallel stream runs in one thread.")
    public static <T> Stream<T> dropWhile(Stream<T> self, Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate);
        return StreamSupport.stream(new Prefix<>(self.spliterator(), predicate, false), false).onClose(self::close);
    }

    public static <T> Stream<T> iterate(T seed, Predicate<? super T> hasNext, UnaryOperator<T> next) {
        Objects.requireNonNull(hasNext);
        return takeWhile(Stream.iterate(seed, next), hasNext);
    }

    public static <T, R> Stream<R> mapMulti(Stream<T> self, BiConsumer<? super T, ? super Consumer<R>> mapper) {
        Objects.requireNonNull(mapper);
        return self.flatMap(element -> {
            Stream.Builder<R> results = Stream.builder();
            mapper.accept(element, results);
            return results.build();
        });
    }

    public static <T> IntStream mapMultiToInt(Stream<T> self, BiConsumer<? super T, ? super IntConsumer> mapper) {
        Objects.requireNonNull(mapper);
        return self.flatMapToInt(element -> {
            IntStream.Builder results = IntStream.builder();
            mapper.accept(element, results);
            return results.build();
        });
    }

    public static <T> LongStream mapMultiToLong(Stream<T> self, BiConsumer<? super T, ? super LongConsumer> mapper) {
        Objects.requireNonNull(mapper);
        return self.flatMapToLong(element -> {
            LongStream.Builder results = LongStream.builder();
            mapper.accept(element, results);
            return results.build();
        });
    }

    public static <T> DoubleStream mapMultiToDouble(Stream<T> self,
                                                    BiConsumer<? super T, ? super DoubleConsumer> mapper) {
        Objects.requireNonNull(mapper);
        return self.flatMapToDouble(element -> {
            DoubleStream.Builder results = DoubleStream.builder();
            mapper.accept(element, results);
            return results.build();
        });
    }

    /** The elements before the first one that does not match, or all from there on. */
    private static final class Prefix<T> implements Spliterator<T> {

        private final Spliterator<T> source;
        private final Predicate<? super T> predicate;
        private final boolean take;
        private boolean searching = true;
        private boolean finished;
        private T current;

        Prefix(Spliterator<T> source, Predicate<? super T> predicate, boolean take) {
            this.source = source;
            this.predicate = predicate;
            this.take = take;
        }

        @Override
        public boolean tryAdvance(Consumer<? super T> action) {
            Objects.requireNonNull(action);
            while (!finished && source.tryAdvance(value -> current = value)) {
                if (searching) {
                    searching = predicate.test(current);
                    if (take != searching) {
                        if (take) {
                            break;
                        }
                        continue;
                    }
                }
                action.accept(current);
                return true;
            }
            finished = true;
            return false;
        }

        @Override
        public Spliterator<T> trySplit() {
            return null;
        }

        @Override
        public long estimateSize() {
            return finished ? 0 : source.estimateSize();
        }

        @Override
        public int characteristics() {
            return source.characteristics() & ~(SIZED | SUBSIZED | SORTED);
        }
    }
}
