package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.Supplier;

/** Replaces {@code System.Logger}. */
@ReplacesType("java.lang.System$Logger")
public interface SystemLogger {

    /** Replaces {@code System.Logger.Level}. */
    @ReplacesType("java.lang.System$Logger$Level")
    enum Level {
        ALL(Integer.MIN_VALUE),
        TRACE(400),
        DEBUG(500),
        INFO(800),
        WARNING(900),
        ERROR(1000),
        OFF(Integer.MAX_VALUE);

        private final int severity;

        Level(int severity) {
            this.severity = severity;
        }

        public final String getName() {
            return name();
        }

        public final int getSeverity() {
            return severity;
        }
    }

    String getName();

    boolean isLoggable(Level level);

    void log(Level level, ResourceBundle bundle, String message, Throwable thrown);

    void log(Level level, ResourceBundle bundle, String format, Object... parameters);

    default void log(Level level, String message) {
        log(level, (ResourceBundle) null, message, (Object[]) null);
    }

    default void log(Level level, Supplier<String> message) {
        Objects.requireNonNull(message);
        if (isLoggable(Objects.requireNonNull(level))) {
            log(level, (ResourceBundle) null, message.get(), (Object[]) null);
        }
    }

    default void log(Level level, Object object) {
        Objects.requireNonNull(object);
        if (isLoggable(Objects.requireNonNull(level))) {
            log(level, (ResourceBundle) null, object.toString(), (Object[]) null);
        }
    }

    default void log(Level level, String message, Throwable thrown) {
        log(level, null, message, thrown);
    }

    default void log(Level level, Supplier<String> message, Throwable thrown) {
        Objects.requireNonNull(message);
        if (isLoggable(Objects.requireNonNull(level))) {
            log(level, null, message.get(), thrown);
        }
    }

    default void log(Level level, String format, Object... parameters) {
        log(level, null, format, parameters);
    }
}
