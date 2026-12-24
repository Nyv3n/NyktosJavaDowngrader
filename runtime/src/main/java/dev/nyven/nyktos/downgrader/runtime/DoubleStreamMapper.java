package dev.nyven.nyktos.downgrader.runtime;

import java.util.function.DoubleConsumer;

/** Replaces {@code DoubleStream.DoubleMapMultiConsumer}. */
@FunctionalInterface
@ReplacesType("java.util.stream.DoubleStream$DoubleMapMultiConsumer")
public interface DoubleStreamMapper {

    void accept(double value, DoubleConsumer results);
}
