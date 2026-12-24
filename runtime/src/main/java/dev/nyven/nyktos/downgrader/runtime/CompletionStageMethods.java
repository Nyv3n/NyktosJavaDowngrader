package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.function.Function;

/** Replacements for {@link CompletionStage}. */
@Replaces("java.util.concurrent.CompletionStage")
public final class CompletionStageMethods {

    private CompletionStageMethods() {
    }

    public static <T> CompletionStage<T> exceptionallyAsync(CompletionStage<T> self,
                                                            Function<Throwable, ? extends T> function) {
        return self.handle((value, failure) -> failure == null ? self
                : self.<T>handleAsync((v, f) -> function.apply(f))).thenCompose(stage -> stage);
    }

    public static <T> CompletionStage<T> exceptionallyAsync(CompletionStage<T> self,
                                                            Function<Throwable, ? extends T> function,
                                                            Executor executor) {
        return self.handle((value, failure) -> failure == null ? self
                : self.<T>handleAsync((v, f) -> function.apply(f), executor)).thenCompose(stage -> stage);
    }

    public static <T> CompletionStage<T> exceptionallyCompose(
            CompletionStage<T> self, Function<Throwable, ? extends CompletionStage<T>> function) {
        return self.handle((value, failure) -> failure == null ? self : function.apply(failure))
                .thenCompose(stage -> stage);
    }

    public static <T> CompletionStage<T> exceptionallyComposeAsync(
            CompletionStage<T> self, Function<Throwable, ? extends CompletionStage<T>> function) {
        return self.handle((value, failure) -> failure == null ? self
                : self.handleAsync((v, f) -> function.apply(f)).<T>thenCompose(stage -> stage))
                .thenCompose(stage -> stage);
    }

    public static <T> CompletionStage<T> exceptionallyComposeAsync(
            CompletionStage<T> self, Function<Throwable, ? extends CompletionStage<T>> function,
            Executor executor) {
        return self.handle((value, failure) -> failure == null ? self
                : self.handleAsync((v, f) -> function.apply(f), executor).<T>thenCompose(stage -> stage))
                .thenCompose(stage -> stage);
    }
}
