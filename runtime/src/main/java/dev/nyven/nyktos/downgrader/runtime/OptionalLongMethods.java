package dev.nyven.nyktos.downgrader.runtime;

import java.util.OptionalLong;
import java.util.function.LongConsumer;
import java.util.stream.LongStream;

/** Replacements for {@link OptionalLong}. */
@Replaces("java.util.OptionalLong")
public final class OptionalLongMethods {

    private OptionalLongMethods() {
    }

    public static boolean isEmpty(OptionalLong self) {
        return !self.isPresent();
    }

    public static long orElseThrow(OptionalLong self) {
        return self.getAsLong();
    }

    public static void ifPresentOrElse(OptionalLong self, LongConsumer action, Runnable emptyAction) {
        if (self.isPresent()) {
            action.accept(self.getAsLong());
        } else {
            emptyAction.run();
        }
    }

    public static LongStream stream(OptionalLong self) {
        return self.isPresent() ? LongStream.of(self.getAsLong()) : LongStream.empty();
    }
}
