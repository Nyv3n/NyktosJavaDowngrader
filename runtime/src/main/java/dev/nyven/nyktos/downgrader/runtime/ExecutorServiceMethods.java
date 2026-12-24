package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;

/** Replacements for {@link ExecutorService}. */
@Replaces("java.util.concurrent.ExecutorService")
public final class ExecutorServiceMethods {

    private ExecutorServiceMethods() {
    }

    public static void close(ExecutorService self) {
        if (self == ForkJoinPool.commonPool()) {
            return;
        }
        boolean terminated = self.isTerminated();
        if (terminated) {
            return;
        }
        self.shutdown();
        boolean interrupted = false;
        while (!terminated) {
            try {
                terminated = self.awaitTermination(1, TimeUnit.DAYS);
            } catch (InterruptedException e) {
                if (!interrupted) {
                    self.shutdownNow();
                    interrupted = true;
                }
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
