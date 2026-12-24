package dev.nyven.nyktos.downgrader.runtime;

import java.time.LocalDate;
import java.time.OffsetTime;

/** Replacements for {@link OffsetTime}. */
@Replaces("java.time.OffsetTime")
public final class OffsetTimeMethods {

    private OffsetTimeMethods() {
    }

    public static long toEpochSecond(OffsetTime self, LocalDate date) {
        return self.atDate(date).toEpochSecond();
    }
}
