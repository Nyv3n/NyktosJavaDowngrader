package dev.nyven.nyktos.downgrader.runtime;

import java.lang.ref.PhantomReference;
import java.lang.ref.ReferenceQueue;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadFactory;

/** Replaces {@code java.lang.ref.Cleaner}. */
@ReplacesType("java.lang.ref.Cleaner")
public final class Cleaner {

    private static final long CHECK_MILLIS = 60_000;

    private final ReferenceQueue<Object> queue = new ReferenceQueue<>();
    private final Set<Action> actions = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private Cleaner() {
    }

    public static Cleaner create() {
        return create(task -> new Thread(task, "Cleaner"));
    }

    public static Cleaner create(ThreadFactory factory) {
        Cleaner cleaner = new Cleaner();
        // The thread must not hold the cleaner, otherwise it would never end.
        ReferenceQueue<Object> queue = cleaner.queue;
        Set<Action> actions = cleaner.actions;
        cleaner.register(cleaner, () -> {
        });
        Thread thread = factory.newThread(() -> run(queue, actions));
        thread.setDaemon(true);
        thread.start();
        return cleaner;
    }

    public Cleanable register(Object object, Runnable action) {
        Action cleanable = new Action(Objects.requireNonNull(object, "obj"), queue, actions,
                Objects.requireNonNull(action, "action"));
        actions.add(cleanable);
        return cleanable;
    }

    private static void run(ReferenceQueue<Object> queue, Set<Action> actions) {
        while (!actions.isEmpty()) {
            try {
                Action action = (Action) queue.remove(CHECK_MILLIS);
                if (action != null) {
                    action.clean();
                }
            } catch (Throwable t) {
                // As in the original: a failing action must not stop the others.
            }
        }
    }

    /** Replaces {@code Cleaner.Cleanable}. */
    @ReplacesType("java.lang.ref.Cleaner$Cleanable")
    public interface Cleanable {
        void clean();
    }

    private static final class Action extends PhantomReference<Object> implements Cleanable {

        private final Set<Action> actions;
        private final Runnable action;

        Action(Object object, ReferenceQueue<Object> queue, Set<Action> actions, Runnable action) {
            super(object, queue);
            this.actions = actions;
            this.action = action;
        }

        @Override
        public void clean() {
            if (actions.remove(this)) {
                clear();
                action.run();
            }
        }
    }
}
