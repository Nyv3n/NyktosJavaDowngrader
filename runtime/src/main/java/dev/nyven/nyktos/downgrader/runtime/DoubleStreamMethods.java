package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.Spliterator;
import java.util.function.DoubleConsumer;
import java.util.function.DoublePredicate;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.DoubleStream;
import java.util.stream.StreamSupport;

/** Replacements for {@link DoubleStream}. */
@Replaces("java.util.stream.DoubleStream")
public final class DoubleStreamMethods {

    private DoubleStreamMethods() {
    }

    @Difference("The rest of a parallel stream runs in one thread.")
    public static DoubleStream takeWhile(DoubleStream self, DoublePredicate predicate) {
        Objects.requireNonNull(predicate);
        return StreamSupport.doubleStream(new Prefix(self.spliterator(), predicate, true), false).onClose(self::close);
    }

    @Difference("The rest of a parallel stream runs in one thread.")
    public static DoubleStream dropWhile(DoubleStream self, DoublePredicate predicate) {
        Objects.requireNonNull(predicate);
        return StreamSupport.doubleStream(new Prefix(self.spliterator(), predicate, false), false).onClose(self::close);
    }

    public static DoubleStream iterate(double seed, DoublePredicate hasNext, DoubleUnaryOperator next) {
        Objects.requireNonNull(hasNext);
        return takeWhile(DoubleStream.iterate(seed, next), hasNext);
    }

    public static DoubleStream mapMulti(DoubleStream self, DoubleStreamMapper mapper) {
        Objects.requireNonNull(mapper);
        return self.flatMap(element -> {
            DoubleStream.Builder results = DoubleStream.builder();
            mapper.accept(element, results);
            return results.build();
        });
    }

    /** The elements before the first one that does not match, or all from there on. */
    private static final class Prefix implements Spliterator.OfDouble {

        private final Spliterator.OfDouble source;
        private final DoublePredicate predicate;
        private final boolean take;
        private boolean searching = true;
        private boolean finished;
        private double current;

        Prefix(Spliterator.OfDouble source, DoublePredicate predicate, boolean take) {
            this.source = source;
            this.predicate = predicate;
            this.take = take;
        }

        @Override
        public boolean tryAdvance(DoubleConsumer action) {
            Objects.requireNonNull(action);
            while (!finished && source.tryAdvance((DoubleConsumer) value -> current = value)) {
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
        public Spliterator.OfDouble trySplit() {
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
