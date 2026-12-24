package dev.nyven.nyktos.downgrader.runtime;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/** Replacements for {@link Thread}. */
@Replaces("java.lang.Thread")
public final class ThreadMethods {

    private ThreadMethods() {
    }

    public static long threadId(Thread self) {
        return self.getId();
    }

    public static void onSpinWait() {
        // Only a hint for the processor.
    }

    public static void sleep(Duration duration) throws InterruptedException {
        long nanos = nanos(duration);
        if (nanos > 0) {
            TimeUnit.NANOSECONDS.sleep(nanos);
        }
    }

    public static boolean join(Thread self, Duration duration) throws InterruptedException {
        if (self.getState() == Thread.State.NEW) {
            throw new IllegalThreadStateException("Thread not started");
        }
        long nanos = nanos(duration);
        if (nanos > 0) {
            TimeUnit.NANOSECONDS.timedJoin(self, nanos);
        }
        return self.getState() == Thread.State.TERMINATED;
    }

    @Difference("Is true for the threads that replace virtual threads.")
    public static boolean isVirtual(Thread self) {
        return self instanceof ThreadBuilderImpl.VirtualThread;
    }

    public static ThreadBuilder.OfPlatform ofPlatform() {
        return new ThreadBuilderImpl.Platform();
    }

    @VirtualThreads
    @Difference("The threads are ordinary daemon threads.")
    public static ThreadBuilder.OfVirtual ofVirtual() {
        return new ThreadBuilderImpl.Virtual();
    }

    @VirtualThreads
    @Difference("The thread is an ordinary daemon thread.")
    public static Thread startVirtualThread(Runnable task) {
        return ofVirtual().start(task);
    }

    private static long nanos(Duration duration) {
        try {
            return duration.toNanos();
        } catch (ArithmeticException e) {
            return duration.isNegative() ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
    }
}
