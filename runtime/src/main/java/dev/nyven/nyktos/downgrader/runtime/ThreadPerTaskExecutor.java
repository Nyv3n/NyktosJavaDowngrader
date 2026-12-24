package dev.nyven.nyktos.downgrader.runtime;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/** Starts a new thread for every task. */
final class ThreadPerTaskExecutor extends AbstractExecutorService {

    private final ThreadFactory factory;
    private final Set<Thread> threads = new HashSet<>(); // also the lock for everything here
    private boolean shutdown;

    ThreadPerTaskExecutor(ThreadFactory factory) {
        this.factory = Objects.requireNonNull(factory);
    }

    @Override
    public void execute(Runnable task) {
        Objects.requireNonNull(task);
        Thread thread = factory.newThread(() -> {
            try {
                task.run();
            } finally {
                finished(Thread.currentThread());
            }
        });
        if (thread == null) {
            throw new RejectedExecutionException();
        }
        synchronized (threads) {
            if (shutdown) {
                throw new RejectedExecutionException();
            }
            threads.add(thread);
        }
        boolean started = false;
        try {
            thread.start();
            started = true;
        } finally {
            if (!started) {
                finished(thread);
            }
        }
    }

    private void finished(Thread thread) {
        synchronized (threads) {
            threads.remove(thread);
            threads.notifyAll();
        }
    }

    @Override
    public void shutdown() {
        synchronized (threads) {
            shutdown = true;
            threads.notifyAll();
        }
    }

    @Override
    public List<Runnable> shutdownNow() {
        synchronized (threads) {
            shutdown();
            for (Thread thread : threads) {
                thread.interrupt();
            }
        }
        return new ArrayList<>(); // every task has been started
    }

    @Override
    public boolean isShutdown() {
        synchronized (threads) {
            return shutdown;
        }
    }

    @Override
    public boolean isTerminated() {
        synchronized (threads) {
            return shutdown && threads.isEmpty();
        }
    }

    @Override
    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        long end = System.nanoTime() + unit.toNanos(timeout);
        synchronized (threads) {
            while (!isTerminated()) {
                long remaining = end - System.nanoTime();
                if (remaining <= 0) {
                    return false;
                }
                TimeUnit.NANOSECONDS.timedWait(threads, remaining);
            }
        }
        return true;
    }
}
