package dev.nyven.nyktos.downgrader;

import java.util.Locale;

/**
 * Something of the JDK that is missing on a target, and what the downgrader does with it.
 *
 * @param name  the class, or class and member
 * @param since the Java version that has it first
 * @param state whether it is converted
 * @param note  the difference to the original or the reason for the refusal, or an empty string
 */
public record SupportEntry(String name, int since, State state, String note) {

    /** What happens when the input uses the entry. */
    public enum State {
        /** It is replaced. */
        SUPPORTED,
        /** It is replaced if {@link Downgrader.Builder#virtualThreadsAsPlatformThreads} is switched on. */
        OPT_IN,
        /** The conversion stops with a problem. */
        REFUSED
    }

    @Override
    public String toString() {
        String text = state.name().toLowerCase(Locale.ROOT).replace('_', '-') + "  Java " + since + "  "
                + name;
        return note.isEmpty() ? text : text + "  (" + note + ")";
    }
}
