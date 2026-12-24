package dev.nyven.nyktos.downgrader.runtime;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.TimeUnit;

/** Replacements for {@link TimeUnit}. */
@Replaces("java.util.concurrent.TimeUnit")
public final class TimeUnitMethods {

    private static final ChronoUnit[] CHRONO_UNITS = {ChronoUnit.NANOS, ChronoUnit.MICROS, ChronoUnit.MILLIS,
            ChronoUnit.SECONDS, ChronoUnit.MINUTES, ChronoUnit.HOURS, ChronoUnit.DAYS};

    private TimeUnitMethods() {
    }

    public static ChronoUnit toChronoUnit(TimeUnit self) {
        return CHRONO_UNITS[self.ordinal()];
    }

    public static TimeUnit of(ChronoUnit unit) {
        java.util.Objects.requireNonNull(unit, "chronoUnit");
        for (TimeUnit candidate : TimeUnit.values()) {
            if (toChronoUnit(candidate) == unit) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("No TimeUnit equivalent for " + unit);
    }

    public static long convert(TimeUnit self, Duration duration) {
        java.math.BigInteger nanos = java.math.BigInteger.valueOf(duration.getSeconds())
                .multiply(java.math.BigInteger.valueOf(1_000_000_000))
                .add(java.math.BigInteger.valueOf(duration.getNano()));
        java.math.BigInteger result = nanos.divide(java.math.BigInteger.valueOf(self.toNanos(1)));
        if (result.bitLength() > 63) {
            return result.signum() < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
        return result.longValue();
    }
}
