package dev.nyven.nyktos.downgrader.runtime;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

/** Replacements for {@link Clock}. */
@Replaces("java.time.Clock")
public final class ClockMethods {

    private ClockMethods() {
    }

    public static Clock tickMillis(ZoneId zone) {
        return Clock.tick(Clock.system(zone), Duration.ofMillis(1));
    }
}
