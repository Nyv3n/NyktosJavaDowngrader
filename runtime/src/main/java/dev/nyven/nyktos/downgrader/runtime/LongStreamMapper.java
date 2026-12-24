package dev.nyven.nyktos.downgrader.runtime;

import java.util.function.LongConsumer;

/** Replaces {@code LongStream.LongMapMultiConsumer}. */
@FunctionalInterface
@ReplacesType("java.util.stream.LongStream$LongMapMultiConsumer")
public interface LongStreamMapper {

    void accept(long value, LongConsumer results);
}
