package dev.nyven.nyktos.downgrader.runtime;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Replacements for {@link LocalTime}. */
@Replaces("java.time.LocalTime")
public final class LocalTimeMethods {

    private LocalTimeMethods() {
    }

    public static LocalTime ofInstant(Instant instant, ZoneId zone) {
        return instant.atZone(zone).toLocalTime();
    }

    public static long toEpochSecond(LocalTime self, LocalDate date, ZoneOffset offset) {
        return date.atTime(self).toEpochSecond(offset);
    }
}
