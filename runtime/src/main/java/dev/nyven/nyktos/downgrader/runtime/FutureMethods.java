package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ForkJoinTask;
import java.util.concurrent.Future;

/** Replacements for {@link Future}. */
@Replaces("java.util.concurrent.Future")
public final class FutureMethods {

    private FutureMethods() {
    }

    public static FutureState state(Future<?> self) {
        if (!self.isDone()) {
            return FutureState.RUNNING;
        }
        if (self.isCancelled()) {
            return FutureState.CANCELLED;
        }
        return failure(self) == null ? FutureState.SUCCESS : FutureState.FAILED;
    }

    public static <V> V resultNow(Future<V> self) {
        if (!self.isDone()) {
            throw new IllegalStateException("Task has not completed");
        }
        if (self.isCancelled()) {
            throw new IllegalStateException("Task was cancelled");
        }
        if (failure(self) != null) {
            throw new IllegalStateException("Task completed with exception");
        }
        return Uninterruptible.get(self);
    }

    public static Throwable exceptionNow(Future<?> self) {
        if (!self.isDone()) {
            throw new IllegalStateException("Task has not completed");
        }
        if (self.isCancelled()) {
            throw new IllegalStateException("Task was cancelled");
        }
        Throwable failure = failure(self);
        if (failure == null) {
            throw new IllegalStateException("Task completed with a result");
        }
        return failure;
    }

    private static Throwable failure(Future<?> self) {
        if (self instanceof ForkJoinTask) {
            return ((ForkJoinTask<?>) self).getException();
        }
        if (self instanceof CompletableFuture) {
            try {
                ((CompletableFuture<?>) self).getNow(null);
                return null;
            } catch (CompletionException e) {
                return e.getCause() == null ? e : e.getCause();
            } catch (CancellationException e) {
                return e;
            }
        }
        try {
            Uninterruptible.get(self);
            return null;
        } catch (UninterruptibleException e) {
            return e.getCause();
        }
    }

    private static final class UninterruptibleException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        UninterruptibleException(Throwable cause) {
            super(cause);
        }
    }

    /** Reads the result of a finished task, also while the current thread is interrupted. */
    private static final class Uninterruptible {

        static <V> V get(Future<V> future) {
            boolean interrupted = false;
            try {
                while (true) {
                    try {
                        return future.get();
                    } catch (InterruptedException e) {
                        interrupted = true;
                    } catch (ExecutionException e) {
                        throw new UninterruptibleException(e.getCause());
                    }
                }
            } finally {
                if (interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }
}
