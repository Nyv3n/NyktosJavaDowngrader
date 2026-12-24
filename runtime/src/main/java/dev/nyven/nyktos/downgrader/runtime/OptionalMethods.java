package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Replacements for {@link Optional}. */
@Replaces("java.util.Optional")
public final class OptionalMethods {

    private OptionalMethods() {
    }

    public static <T> boolean isEmpty(Optional<T> self) {
        return !self.isPresent();
    }

    public static <T> T orElseThrow(Optional<T> self) {
        return self.get();
    }

    public static <T> void ifPresentOrElse(Optional<T> self, Consumer<? super T> action, Runnable emptyAction) {
        if (self.isPresent()) {
            action.accept(self.get());
        } else {
            emptyAction.run();
        }
    }

    public static <T> Stream<T> stream(Optional<T> self) {
        return self.isPresent() ? Stream.of(self.get()) : Stream.empty();
    }

    @SuppressWarnings("unchecked")
    public static <T> Optional<T> or(Optional<T> self, Supplier<? extends Optional<? extends T>> supplier) {
        Objects.requireNonNull(supplier);
        return self.isPresent() ? self : Objects.requireNonNull((Optional<T>) supplier.get());
    }
}
