package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.Spliterator;
import java.util.function.LongConsumer;
import java.util.function.LongPredicate;
import java.util.function.LongUnaryOperator;
import java.util.stream.LongStream;
import java.util.stream.StreamSupport;

/** Replacements for {@link LongStream}. */
@Replaces("java.util.stream.LongStream")
public final class LongStreamMethods {

    private LongStreamMethods() {
    }

    @Difference("The rest of a parallel stream runs in one thread.")
    public static LongStream takeWhile(LongStream self, LongPredicate predicate) {
        Objects.requireNonNull(predicate);
        return StreamSupport.longStream(new Prefix(self.spliterator(), predicate, true), false).onClose(self::close);
    }

    @Difference("The rest of a parallel stream runs in one thread.")
    public static LongStream dropWhile(LongStream self, LongPredicate predicate) {
        Objects.requireNonNull(predicate);
        return StreamSupport.longStream(new Prefix(self.spliterator(), predicate, false), false).onClose(self::close);
    }

    public static LongStream iterate(long seed, LongPredicate hasNext, LongUnaryOperator next) {
        Objects.requireNonNull(hasNext);
        return takeWhile(LongStream.iterate(seed, next), hasNext);
    }

    public static LongStream mapMulti(LongStream self, LongStreamMapper mapper) {
        Objects.requireNonNull(mapper);
        return self.flatMap(element -> {
            LongStream.Builder results = LongStream.builder();
            mapper.accept(element, results);
            return results.build();
        });
    }

    /** The elements before the first one that does not match, or all from there on. */
    private static final class Prefix implements Spliterator.OfLong {

        private final Spliterator.OfLong source;
        private final LongPredicate predicate;
        private final boolean take;
        private boolean searching = true;
        private boolean finished;
        private long current;

        Prefix(Spliterator.OfLong source, LongPredicate predicate, boolean take) {
            this.source = source;
            this.predicate = predicate;
            this.take = take;
        }

        @Override
        public boolean tryAdvance(LongConsumer action) {
            Objects.requireNonNull(action);
            while (!finished && source.tryAdvance((LongConsumer) value -> current = value)) {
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
        public Spliterator.OfLong trySplit() {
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
