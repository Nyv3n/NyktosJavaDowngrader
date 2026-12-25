package dev.nyven.nyktos.downgrader;

import java.util.Locale;

/**
 * A JDK class or member that is missing on a target.
 *
 * @param name  the class or member
 * @param since the Java version that added it
 * @param state how it is handled
 * @param note  the known difference or the reason for the refusal, may be empty
 */
public record SupportEntry(String name, int since, State state, String note) {

    /** How a missing class or member is handled. */
    public enum State {
        /** Replaced. */
        SUPPORTED,
        /** Replaced if {@link Downgrader.Builder#virtualThreadsAsPlatformThreads} is enabled. */
        OPT_IN,
        /** Reported as a problem. */
        REFUSED
    }

    @Override
    public String toString() {
        String text = state.name().toLowerCase(Locale.ROOT).replace('_', '-') + "  Java " + since + "  "
                + name;
        return note.isEmpty() ? text : text + "  (" + note + ")";
    }
}
