package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.Spliterator;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;

/** Replacements for {@link IntStream}. */
@Replaces("java.util.stream.IntStream")
public final class IntStreamMethods {

    private IntStreamMethods() {
    }

    @Difference("The rest of a parallel stream runs in one thread.")
    public static IntStream takeWhile(IntStream self, IntPredicate predicate) {
        Objects.requireNonNull(predicate);
        return StreamSupport.intStream(new Prefix(self.spliterator(), predicate, true), false).onClose(self::close);
    }

    @Difference("The rest of a parallel stream runs in one thread.")
    public static IntStream dropWhile(IntStream self, IntPredicate predicate) {
        Objects.requireNonNull(predicate);
        return StreamSupport.intStream(new Prefix(self.spliterator(), predicate, false), false).onClose(self::close);
    }

    public static IntStream iterate(int seed, IntPredicate hasNext, IntUnaryOperator next) {
        Objects.requireNonNull(hasNext);
        return takeWhile(IntStream.iterate(seed, next), hasNext);
    }

    public static IntStream mapMulti(IntStream self, IntStreamMapper mapper) {
        Objects.requireNonNull(mapper);
        return self.flatMap(element -> {
            IntStream.Builder results = IntStream.builder();
            mapper.accept(element, results);
            return results.build();
        });
    }

    /** The elements before the first one that does not match, or all from there on. */
    private static final class Prefix implements Spliterator.OfInt {

        private final Spliterator.OfInt source;
        private final IntPredicate predicate;
        private final boolean take;
        private boolean searching = true;
        private boolean finished;
        private int current;

        Prefix(Spliterator.OfInt source, IntPredicate predicate, boolean take) {
            this.source = source;
            this.predicate = predicate;
            this.take = take;
        }

        @Override
        public boolean tryAdvance(IntConsumer action) {
            Objects.requireNonNull(action);
            while (!finished && source.tryAdvance((IntConsumer) value -> current = value)) {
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
        public Spliterator.OfInt trySplit() {
            return null;
        }

        @Override
        public long estimateSize() {
            return finished ? 0 : source.estimateSize();
        }

        @Override
        public int characteristics() {
            return source.characteristics() & ~(Spliterator.SIZED | Spliterator.SUBSIZED | Spliterator.SORTED);
        }
    }
}
