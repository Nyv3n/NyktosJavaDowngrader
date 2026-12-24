package dev.nyven.nyktos.downgrader.runtime;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.stream.LongStream;
import java.util.stream.Stream;

/** Replacements for {@link LocalDate}. */
@Replaces("java.time.LocalDate")
public final class LocalDateMethods {

    private LocalDateMethods() {
    }

    public static LocalDate EPOCH() {
        return LocalDate.ofEpochDay(0);
    }

    public static LocalDate ofInstant(Instant instant, ZoneId zone) {
        return instant.atZone(zone).toLocalDate();
    }

    public static long toEpochSecond(LocalDate self, LocalTime time, ZoneOffset offset) {
        return self.atTime(time).toEpochSecond(offset);
    }

    public static Stream<LocalDate> datesUntil(LocalDate self, LocalDate end) {
        if (end.isBefore(self)) {
            throw new IllegalArgumentException(end + " < " + self);
        }
        return LongStream.range(self.toEpochDay(), end.toEpochDay()).mapToObj(LocalDate::ofEpochDay);
    }

    public static Stream<LocalDate> datesUntil(LocalDate self, LocalDate end, Period step) {
        if (step.isZero()) {
            throw new IllegalArgumentException("step is zero");
        }
        long months = step.toTotalMonths();
        if (months > 0 && step.getDays() < 0 || months < 0 && step.getDays() > 0) {
            throw new IllegalArgumentException("period months and days are of opposite sign");
        }
        boolean forward = months > 0 || step.getDays() > 0;
        if (!end.equals(self) && forward != end.isAfter(self)) {
            throw new IllegalArgumentException(forward ? end + " < " + self : end + " > " + self);
        }
        return LongStreamMethods.iterate(0,
                i -> forward ? date(self, step, i).isBefore(end) : date(self, step, i).isAfter(end),
                i -> i + 1).mapToObj(i -> date(self, step, i));
    }

    private static LocalDate date(LocalDate start, Period step, long count) {
        return start.plusMonths(step.toTotalMonths() * count).plusDays(step.getDays() * count);
    }
}
