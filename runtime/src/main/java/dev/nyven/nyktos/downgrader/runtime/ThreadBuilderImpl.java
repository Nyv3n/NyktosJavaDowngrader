package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicLong;

/** The thread builders. */
@Difference("Thread locals are always inherited.")
abstract class ThreadBuilderImpl implements ThreadBuilder {

    private String name;
    private AtomicLong counter;
    private Thread.UncaughtExceptionHandler handler;

    final void setName(String name) {
        this.name = Objects.requireNonNull(name);
        counter = null;
    }

    final void setName(String prefix, long start) {
        if (start < 0) {
            throw new IllegalArgumentException("'start' is negative");
        }
        name = Objects.requireNonNull(prefix);
        counter = new AtomicLong(start);
    }

    final void setHandler(Thread.UncaughtExceptionHandler handler) {
        this.handler = Objects.requireNonNull(handler);
    }

    @Override
    public Thread unstarted(Runnable task) {
        Objects.requireNonNull(task);
        Thread thread = newThread(task, name == null ? null : counter == null ? name : name + counter.getAndIncrement());
        if (handler != null) {
            thread.setUncaughtExceptionHandler(handler);
        }
        return thread;
    }

    abstract Thread newThread(Runnable task, String name);

    @Override
    public Thread start(Runnable task) {
        Thread thread = unstarted(task);
        thread.start();
        return thread;
    }

    @Override
    public ThreadFactory factory() {
        return this::unstarted;
    }

    /** Builds ordinary threads. */
    static final class Platform extends ThreadBuilderImpl implements OfPlatform {

        private ThreadGroup group;
        private Boolean daemon;
        private int priority;
        private long stackSize;

        @Override
        Thread newThread(Runnable task, String name) {
            Thread thread = new Thread(group, task, "", stackSize);
            thread.setName(name == null ? new Thread().getName() : name);
            if (daemon != null) {
                thread.setDaemon(daemon);
            }
            if (priority != 0) {
                thread.setPriority(priority);
            }
            return thread;
        }

        @Override
        public OfPlatform name(String name) {
            setName(name);
            return this;
        }

        @Override
        public OfPlatform name(String prefix, long start) {
            setName(prefix, start);
            return this;
        }

        @Override
        public OfPlatform inheritInheritableThreadLocals(boolean inherit) {
            return this;
        }

        @Override
        public OfPlatform uncaughtExceptionHandler(Thread.UncaughtExceptionHandler handler) {
            setHandler(handler);
            return this;
        }

        @Override
        public OfPlatform group(ThreadGroup group) {
            this.group = Objects.requireNonNull(group);
            return this;
        }

        @Override
        public OfPlatform daemon(boolean on) {
            daemon = on;
            return this;
        }

        @Override
        public OfPlatform priority(int priority) {
            if (priority < Thread.MIN_PRIORITY || priority > Thread.MAX_PRIORITY) {
                throw new IllegalArgumentException();
            }
            this.priority = priority;
            return this;
        }

        @Override
        public OfPlatform stackSize(long stackSize) {
            if (stackSize < 0) {
                throw new IllegalArgumentException();
            }
            this.stackSize = stackSize;
            return this;
        }
    }

    /** Builds the threads that stand in for virtual threads. */
    static final class Virtual extends ThreadBuilderImpl implements OfVirtual {

        @Override
        Thread newThread(Runnable task, String name) {
            return new VirtualThread(task, name == null ? "" : name);
        }

        @Override
        public OfVirtual name(String name) {
            setName(name);
            return this;
        }

        @Override
        public OfVirtual name(String prefix, long start) {
            setName(prefix, start);
            return this;
        }

        @Override
        public OfVirtual inheritInheritableThreadLocals(boolean inherit) {
            return this;
        }

        @Override
        public OfVirtual uncaughtExceptionHandler(Thread.UncaughtExceptionHandler handler) {
            setHandler(handler);
            return this;
        }
    }

    /** An ordinary daemon thread that stands in for a virtual thread. */
    static final class VirtualThread extends Thread {

        VirtualThread(Runnable task, String name) {
            super(task, name);
            setDaemon(true);
            setPriority(NORM_PRIORITY);
        }
    }
}
