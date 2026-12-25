package dev.nyven.nyktos.downgrader.runtime;

import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.Supplier;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/** Passes the messages to {@code java.util.logging}, which is what the JDK does by default. */
final class SystemLoggerImpl implements SystemLogger {

    private final Logger logger;
    private final ResourceBundle defaultBundle;

    SystemLoggerImpl(Logger logger, ResourceBundle defaultBundle) {
        this.logger = logger;
        this.defaultBundle = defaultBundle;
    }

    @Override
    public String getName() {
        return logger.getName();
    }

    @Override
    public boolean isLoggable(Level level) {
        return logger.isLoggable(convert(level));
    }

    @Override
    public void log(Level level, ResourceBundle bundle, String message, Throwable thrown) {
        write(level, bundle == null ? defaultBundle : bundle, message, null, thrown);
    }

    @Override
    public void log(Level level, ResourceBundle bundle, String format, Object... parameters) {
        write(level, bundle == null ? defaultBundle : bundle, format, parameters, null);
    }

    // The texts of the next three are complete. They are not looked up in the default bundle.

    @Override
    public void log(Level level, Supplier<String> message) {
        log(level, message, null);
    }

    @Override
    public void log(Level level, Object object) {
        Objects.requireNonNull(object);
        log(level, (Supplier<String>) object::toString, null);
    }

    @Override
    public void log(Level level, Supplier<String> message, Throwable thrown) {
        Objects.requireNonNull(message);
        if (isLoggable(level)) {
            write(level, null, message.get(), null, thrown);
        }
    }

    private void write(Level level, ResourceBundle bundle, String message, Object[] parameters, Throwable thrown) {
        if (!isLoggable(level)) {
            return;
        }
        LogRecord record = new LogRecord(convert(level), message);
        record.setLoggerName(logger.getName());
        record.setParameters(parameters);
        record.setThrown(thrown);
        if (bundle != null) {
            record.setResourceBundle(bundle);
            record.setResourceBundleName(bundle.getBaseBundleName());
        }
        setCaller(record);
        logger.log(record);
    }

    /** The logger would name this class as the origin of the message. */
    private static void setCaller(LogRecord record) {
        String ownName = SystemLogger.class.getName();
        for (StackTraceElement element : new Throwable().getStackTrace()) {
            if (!element.getClassName().startsWith(ownName)) {
                record.setSourceClassName(element.getClassName());
                record.setSourceMethodName(element.getMethodName());
                return;
            }
        }
    }

    private static java.util.logging.Level convert(Level level) {
        switch (level) {
            case ALL: return java.util.logging.Level.ALL;
            case TRACE: return java.util.logging.Level.FINER;
            case DEBUG: return java.util.logging.Level.FINE;
            case INFO: return java.util.logging.Level.INFO;
            case WARNING: return java.util.logging.Level.WARNING;
            case ERROR: return java.util.logging.Level.SEVERE;
            default: return java.util.logging.Level.OFF;
        }
    }
}
