package dev.nyven.nyktos.downgrader.runtime;

import java.util.OptionalInt;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

/** Replacements for {@link OptionalInt}. */
@Replaces("java.util.OptionalInt")
public final class OptionalIntMethods {

    private OptionalIntMethods() {
    }

    public static boolean isEmpty(OptionalInt self) {
        return !self.isPresent();
    }

    public static int orElseThrow(OptionalInt self) {
        return self.getAsInt();
    }

    public static void ifPresentOrElse(OptionalInt self, IntConsumer action, Runnable emptyAction) {
        if (self.isPresent()) {
            action.accept(self.getAsInt());
        } else {
            emptyAction.run();
        }
    }

    public static IntStream stream(OptionalInt self) {
        return self.isPresent() ? IntStream.of(self.getAsInt()) : IntStream.empty();
    }
}
