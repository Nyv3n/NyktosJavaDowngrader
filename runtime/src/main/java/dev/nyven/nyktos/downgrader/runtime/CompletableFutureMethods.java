package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.function.Supplier;

/** Replacements for {@link CompletableFuture}. */
@Replaces("java.util.concurrent.CompletableFuture")
public final class CompletableFutureMethods {

    private CompletableFutureMethods() {
    }

    public static <T> CompletableFuture<T> failedFuture(Throwable failure) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(Objects.requireNonNull(failure));
        return future;
    }

    @Difference("The result is a CompletableFuture that can be completed from outside.")
    public static <T> CompletionStage<T> completedStage(T value) {
        return CompletableFuture.completedFuture(value);
    }

    @Difference("The result is a CompletableFuture that can be completed from outside.")
    public static <T> CompletionStage<T> failedStage(Throwable failure) {
        return failedFuture(failure);
    }

    public static <T> CompletableFuture<T> copy(CompletableFuture<T> self) {
        return self.thenApply(value -> value);
    }

    @Difference("The result is a CompletableFuture that can be completed from outside.")
    public static <T> CompletionStage<T> minimalCompletionStage(CompletableFuture<T> self) {
        return copy(self);
    }

    public static <T, U> CompletableFuture<U> newIncompleteFuture(CompletableFuture<T> self) {
        return new CompletableFuture<>();
    }

    public static <T> Executor defaultExecutor(CompletableFuture<T> self) {
        return defaultExecutor();
    }

    public static <T> CompletableFuture<T> completeAsync(CompletableFuture<T> self,
                                                         Supplier<? extends T> supplier) {
        return completeAsync(self, supplier, defaultExecutor());
    }

    public static <T> CompletableFuture<T> completeAsync(CompletableFuture<T> self,
                                                         Supplier<? extends T> supplier, Executor executor) {
        Objects.requireNonNull(supplier);
        executor.execute(() -> {
            if (self.isDone()) {
                return;
            }
            try {
                self.complete(supplier.get());
            } catch (Throwable t) {
                self.completeExceptionally(t);
            }
        });
        return self;
    }

    public static <T> CompletableFuture<T> orTimeout(CompletableFuture<T> self, long timeout, TimeUnit unit) {
        Objects.requireNonNull(unit);
        return after(self, timeout, unit, () -> self.completeExceptionally(new TimeoutException()));
    }

    public static <T> CompletableFuture<T> completeOnTimeout(CompletableFuture<T> self, T value, long timeout,
                                                             TimeUnit unit) {
        Objects.requireNonNull(unit);
        return after(self, timeout, unit, () -> self.complete(value));
    }

    public static Executor delayedExecutor(long delay, TimeUnit unit) {
        return delayedExecutor(delay, unit, defaultExecutor());
    }

    public static Executor delayedExecutor(long delay, TimeUnit unit, Executor executor) {
        Objects.requireNonNull(unit);
        Objects.requireNonNull(executor);
        return task -> Timer.THREAD.schedule(() -> executor.execute(task), delay, unit);
    }

    public static <T> CompletableFuture<T> exceptionallyAsync(CompletableFuture<T> self,
                                                              Function<Throwable, ? extends T> function) {
        return CompletionStageMethods.exceptionallyAsync(self, function).toCompletableFuture();
    }

    public static <T> CompletableFuture<T> exceptionallyAsync(CompletableFuture<T> self,
                                                              Function<Throwable, ? extends T> function,
                                                              Executor executor) {
        return CompletionStageMethods.exceptionallyAsync(self, function, executor).toCompletableFuture();
    }

    public static <T> CompletableFuture<T> exceptionallyCompose(
            CompletableFuture<T> self, Function<Throwable, ? extends CompletionStage<T>> function) {
        return CompletionStageMethods.exceptionallyCompose(self, function).toCompletableFuture();
    }

    public static <T> CompletableFuture<T> exceptionallyComposeAsync(
            CompletableFuture<T> self, Function<Throwable, ? extends CompletionStage<T>> function) {
        return CompletionStageMethods.exceptionallyComposeAsync(self, function).toCompletableFuture();
    }

    public static <T> CompletableFuture<T> exceptionallyComposeAsync(
            CompletableFuture<T> self, Function<Throwable, ? extends CompletionStage<T>> function,
            Executor executor) {
        return CompletionStageMethods.exceptionallyComposeAsync(self, function, executor).toCompletableFuture();
    }

    /** The executor that the {@code Async} methods without an executor use. */
    private static Executor defaultExecutor() {
        return ForkJoinPool.getCommonPoolParallelism() > 1 ? ForkJoinPool.commonPool()
                : task -> new Thread(task).start();
    }

    private static <T> CompletableFuture<T> after(CompletableFuture<T> future, long timeout, TimeUnit unit,
                                                  Runnable action) {
        if (!future.isDone()) {
            ScheduledFuture<?> timer = Timer.THREAD.schedule(action, timeout, unit);
            future.whenComplete((value, failure) -> timer.cancel(false));
        }
        return future;
    }

    private static final class Timer {

        static final ScheduledThreadPoolExecutor THREAD = new ScheduledThreadPoolExecutor(1, task -> {
            Thread thread = new Thread(task, "CompletableFutureDelayScheduler");
            thread.setDaemon(true);
            return thread;
        });

        static {
            THREAD.setRemoveOnCancelPolicy(true);
        }
    }
}
