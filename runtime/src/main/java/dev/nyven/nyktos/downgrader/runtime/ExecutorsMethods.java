package dev.nyven.nyktos.downgrader.runtime;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/** Replacements for {@link Executors}. */
@Replaces("java.util.concurrent.Executors")
public final class ExecutorsMethods {

    private ExecutorsMethods() {
    }

    public static ExecutorService newThreadPerTaskExecutor(ThreadFactory factory) {
        return new ThreadPerTaskExecutor(factory);
    }

    @VirtualThreads
    @Difference("The threads are ordinary daemon threads.")
    public static ExecutorService newVirtualThreadPerTaskExecutor() {
        return new ThreadPerTaskExecutor(ThreadMethods.ofVirtual().factory());
    }
}
