package dev.nyven.nyktos.downgrader.runtime;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Replacements for {@code InstantSource}. On the target every instant source is a {@link Clock}. */
@Replaces("java.time.InstantSource")
public final class InstantSourceMethods {

    private InstantSourceMethods() {
    }

    public static Object system() {
        return Clock.systemUTC();
    }

    public static Object tick(Object source, Duration duration) {
        return Clock.tick((Clock) source, duration);
    }

    public static Object fixed(Instant instant) {
        return Clock.fixed(instant, ZoneOffset.UTC);
    }

    public static Object offset(Object source, Duration duration) {
        return Clock.offset((Clock) source, duration);
    }

    public static Instant instant(Object self) {
        return ((Clock) self).instant();
    }

    public static long millis(Object self) {
        return ((Clock) self).millis();
    }

    public static Clock withZone(Object self, ZoneId zone) {
        return ((Clock) self).withZone(zone);
    }
}
