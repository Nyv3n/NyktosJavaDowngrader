package dev.nyven.nyktos.downgrader.runtime;

import java.util.OptionalDouble;
import java.util.function.DoubleConsumer;
import java.util.stream.DoubleStream;

/** Replacements for {@link OptionalDouble}. */
@Replaces("java.util.OptionalDouble")
public final class OptionalDoubleMethods {

    private OptionalDoubleMethods() {
    }

    public static boolean isEmpty(OptionalDouble self) {
        return !self.isPresent();
    }

    public static double orElseThrow(OptionalDouble self) {
        return self.getAsDouble();
    }

    public static void ifPresentOrElse(OptionalDouble self, DoubleConsumer action, Runnable emptyAction) {
        if (self.isPresent()) {
            action.accept(self.getAsDouble());
        } else {
            emptyAction.run();
        }
    }

    public static DoubleStream stream(OptionalDouble self) {
        return self.isPresent() ? DoubleStream.of(self.getAsDouble()) : DoubleStream.empty();
    }
}
