package dev.nyven.nyktos.downgrader.runtime;

import java.util.function.IntConsumer;

/** Replaces {@code IntStream.IntMapMultiConsumer}. */
@FunctionalInterface
@ReplacesType("java.util.stream.IntStream$IntMapMultiConsumer")
public interface IntStreamMapper {

    void accept(int value, IntConsumer results);
}
