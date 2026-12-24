package dev.nyven.nyktos.downgrader.runtime;

import java.math.BigInteger;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalUnit;
import java.time.temporal.UnsupportedTemporalTypeException;

/** Replacements for {@link Duration}. */
@Replaces("java.time.Duration")
public final class DurationMethods {

    private static final long NANOS_PER_DAY = 86_400_000_000_000L;

    private DurationMethods() {
    }

    public static long toSeconds(Duration self) {
        return self.getSeconds();
    }

    public static long toDaysPart(Duration self) {
        return self.getSeconds() / 86_400;
    }

    public static int toHoursPart(Duration self) {
        return (int) (self.toHours() % 24);
    }

    public static int toMinutesPart(Duration self) {
        return (int) (self.toMinutes() % 60);
    }

    public static int toSecondsPart(Duration self) {
        return (int) (self.getSeconds() % 60);
    }

    public static int toMillisPart(Duration self) {
        return self.getNano() / 1_000_000;
    }

    public static int toNanosPart(Duration self) {
        return self.getNano();
    }

    public static boolean isPositive(Duration self) {
        return self.getSeconds() > 0 || self.getSeconds() == 0 && self.getNano() > 0;
    }

    public static long dividedBy(Duration self, Duration divisor) {
        if (divisor.isZero()) {
            throw new ArithmeticException("Cannot divide by zero");
        }
        return nanos(self).divide(nanos(divisor)).longValueExact();
    }

    public static Duration truncatedTo(Duration self, TemporalUnit unit) {
        if (unit == ChronoUnit.SECONDS && (self.getSeconds() >= 0 || self.getNano() == 0)) {
            return Duration.ofSeconds(self.getSeconds());
        }
        if (unit == ChronoUnit.NANOS) {
            return self;
        }
        Duration unitDuration = unit.getDuration();
        if (unitDuration.getSeconds() > 86_400) {
            throw new UnsupportedTemporalTypeException("Unit is too large to be used for truncation");
        }
        long unitNanos = unitDuration.toNanos();
        if (NANOS_PER_DAY % unitNanos != 0) {
            throw new UnsupportedTemporalTypeException("Unit must divide into a standard day without remainder");
        }
        long nanosOfDay = self.getSeconds() % 86_400 * 1_000_000_000L + self.getNano();
        return self.plusNanos(nanosOfDay / unitNanos * unitNanos - nanosOfDay);
    }

    private static BigInteger nanos(Duration duration) {
        return BigInteger.valueOf(duration.getSeconds()).multiply(BigInteger.valueOf(1_000_000_000))
                .add(BigInteger.valueOf(duration.getNano()));
    }
}
