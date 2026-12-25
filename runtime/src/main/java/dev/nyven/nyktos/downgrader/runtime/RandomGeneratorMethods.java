package dev.nyven.nyktos.downgrader.runtime;

import java.security.SecureRandom;
import java.util.Objects;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

/**
 * Replacements for {@code RandomGenerator}. On the target a generator is a {@link Random} or a
 * {@link SplittableRandom}. With the same seed the results are the same as on Java 21.
 */
@Replaces("java.util.random.RandomGenerator")
public final class RandomGeneratorMethods {

    private RandomGeneratorMethods() {
    }

    @Difference("Uses the algorithm of java.util.Random.")
    public static Object getDefault() {
        return new Random();
    }

    @Difference("Knows only Random, SecureRandom and SplittableRandom.")
    public static Object of(String name) {
        switch (Objects.requireNonNull(name)) {
            case "Random": return new Random();
            case "SecureRandom": return new SecureRandom();
            case "SplittableRandom": return new SplittableRandom();
            default: throw new IllegalArgumentException("No implementation of the random number generator algorithm \""
                    + name + "\" is available");
        }
    }

    public static boolean isDeprecated(Object self) {
        return false;
    }

    public static int nextInt(Object self) {
        return self instanceof Random ? ((Random) self).nextInt() : splittable(self).nextInt();
    }

    public static long nextLong(Object self) {
        return self instanceof Random ? ((Random) self).nextLong() : splittable(self).nextLong();
    }

    public static boolean nextBoolean(Object self) {
        return self instanceof Random ? ((Random) self).nextBoolean() : splittable(self).nextBoolean();
    }

    public static double nextDouble(Object self) {
        return self instanceof Random ? ((Random) self).nextDouble() : splittable(self).nextDouble();
    }

    public static float nextFloat(Object self) {
        return self instanceof Random ? ((Random) self).nextFloat() : (nextInt(self) >>> 8) * 0x1p-24f;
    }

    public static void nextBytes(Object self, byte[] bytes) {
        if (self instanceof Random) {
            ((Random) self).nextBytes(bytes);
            return;
        }
        for (int i = 0; i < bytes.length; ) {
            long value = nextLong(self);
            for (int end = Math.min(bytes.length, i + 8); i < end; value >>>= 8) {
                bytes[i++] = (byte) value;
            }
        }
    }

    @Difference("The values are distributed the same, but are not the same values.")
    public static double nextExponential(Object self) {
        return Math.abs(Math.log1p(-nextDouble(self)));
    }

    @Difference("For a SplittableRandom the values are distributed the same, but are not the same values.")
    public static double nextGaussian(Object self) {
        return self instanceof Random ? ((Random) self).nextGaussian() : new Random(nextLong(self)).nextGaussian();
    }

    @Difference("The values are distributed the same, but are not the same values.")
    public static double nextGaussian(Object self, double mean, double deviation) {
        if (deviation < 0) {
            throw new IllegalArgumentException("standard deviation must be non-negative");
        }
        return mean + deviation * nextGaussian(self);
    }

    public static int nextInt(Object self, int bound) {
        if (self instanceof Random) {
            return ((Random) self).nextInt(bound);
        }
        return splittable(self).nextInt(bound);
    }

    public static int nextInt(Object self, int origin, int bound) {
        checkRange(origin < bound);
        int range = bound - origin;
        int value = nextInt(self);
        if ((range & range - 1) == 0) {
            return (value & range - 1) + origin; // also for the range 2^31
        }
        if (range < 0) { // larger than an int
            while (value < origin || value >= bound) {
                value = nextInt(self);
            }
            return value;
        }
        int candidate = value >>> 1;
        while (candidate + (range - 1) - (value = candidate % range) < 0) { // drops the uneven rest
            candidate = nextInt(self) >>> 1;
        }
        return value + origin;
    }

    public static long nextLong(Object self, long bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive");
        }
        return nextLong(self, 0, bound);
    }

    public static long nextLong(Object self, long origin, long bound) {
        checkRange(origin < bound);
        long range = bound - origin;
        long value = nextLong(self);
        if ((range & range - 1) == 0) {
            return (value & range - 1) + origin;
        }
        if (range < 0) {
            while (value < origin || value >= bound) {
                value = nextLong(self);
            }
            return value;
        }
        long candidate = value >>> 1;
        while (candidate + (range - 1) - (value = candidate % range) < 0) {
            candidate = nextLong(self) >>> 1;
        }
        return value + origin;
    }

    public static double nextDouble(Object self, double bound) {
        if (!(bound > 0 && bound < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("bound must be finite and positive");
        }
        double value = nextDouble(self) * bound;
        return value >= bound ? Math.nextDown(bound) : value;
    }

    public static double nextDouble(Object self, double origin, double bound) {
        checkRange(origin < bound && bound - origin < Double.POSITIVE_INFINITY);
        double value = nextDouble(self) * (bound - origin) + origin;
        return value >= bound ? Math.nextDown(bound) : value;
    }

    public static float nextFloat(Object self, float bound) {
        if (!(bound > 0 && bound < Float.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("bound must be finite and positive");
        }
        float value = nextFloat(self) * bound;
        return value >= bound ? Math.nextDown(bound) : value;
    }

    public static float nextFloat(Object self, float origin, float bound) {
        checkRange(origin < bound && bound - origin < Float.POSITIVE_INFINITY);
        float value = nextFloat(self) * (bound - origin) + origin;
        return value >= bound ? Math.nextDown(bound) : value;
    }

    public static IntStream ints(Object self) {
        return IntStream.generate(() -> nextInt(self)).sequential();
    }

    public static IntStream ints(Object self, long size) {
        checkSize(size);
        return ints(self).limit(size);
    }

    public static IntStream ints(Object self, int origin, int bound) {
        checkRange(origin < bound);
        return IntStream.generate(() -> nextInt(self, origin, bound)).sequential();
    }

    public static IntStream ints(Object self, long size, int origin, int bound) {
        checkSize(size);
        return ints(self, origin, bound).limit(size);
    }

    public static LongStream longs(Object self) {
        return LongStream.generate(() -> nextLong(self)).sequential();
    }

    public static LongStream longs(Object self, long size) {
        checkSize(size);
        return longs(self).limit(size);
    }

    public static LongStream longs(Object self, long origin, long bound) {
        checkRange(origin < bound);
        return LongStream.generate(() -> nextLong(self, origin, bound)).sequential();
    }

    public static LongStream longs(Object self, long size, long origin, long bound) {
        checkSize(size);
        return longs(self, origin, bound).limit(size);
    }

    public static DoubleStream doubles(Object self) {
        return DoubleStream.generate(() -> nextDouble(self)).sequential();
    }

    public static DoubleStream doubles(Object self, long size) {
        checkSize(size);
        return doubles(self).limit(size);
    }

    public static DoubleStream doubles(Object self, double origin, double bound) {
        checkRange(origin < bound && bound - origin < Double.POSITIVE_INFINITY);
        return DoubleStream.generate(() -> nextDouble(self, origin, bound)).sequential();
    }

    public static DoubleStream doubles(Object self, long size, double origin, double bound) {
        checkSize(size);
        return doubles(self, origin, bound).limit(size);
    }

    private static SplittableRandom splittable(Object generator) {
        return (SplittableRandom) generator;
    }

    private static void checkRange(boolean valid) {
        if (!valid) {
            throw new IllegalArgumentException("bound must be greater than origin");
        }
    }

    private static void checkSize(long size) {
        if (size < 0) {
            throw new IllegalArgumentException("size must be non-negative");
        }
    }
}
