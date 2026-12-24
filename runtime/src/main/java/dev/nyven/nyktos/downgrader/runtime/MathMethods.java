package dev.nyven.nyktos.downgrader.runtime;

import java.math.BigDecimal;
import java.math.BigInteger;

/** Replacements for {@link Math} and {@link StrictMath}. */
@Replaces({"java.lang.Math", "java.lang.StrictMath"})
public final class MathMethods {

    private MathMethods() {
    }

    public static int clamp(long value, int min, int max) {
        checkRange(min <= max, min, max);
        return (int) Math.min(max, Math.max(value, min));
    }

    public static long clamp(long value, long min, long max) {
        checkRange(min <= max, min, max);
        return Math.min(max, Math.max(value, min));
    }

    public static double clamp(double value, double min, double max) {
        if (Double.isNaN(min)) {
            throw new IllegalArgumentException("min is NaN");
        }
        if (Double.isNaN(max)) {
            throw new IllegalArgumentException("max is NaN");
        }
        checkRange(Double.compare(min, max) <= 0, min, max);
        return Math.min(max, Math.max(value, min));
    }

    public static float clamp(float value, float min, float max) {
        if (Float.isNaN(min)) {
            throw new IllegalArgumentException("min is NaN");
        }
        if (Float.isNaN(max)) {
            throw new IllegalArgumentException("max is NaN");
        }
        checkRange(Float.compare(min, max) <= 0, min, max);
        return Math.min(max, Math.max(value, min));
    }

    public static int absExact(int a) {
        if (a == Integer.MIN_VALUE) {
            throw new ArithmeticException("Overflow to represent absolute value of Integer.MIN_VALUE");
        }
        return Math.abs(a);
    }

    public static long absExact(long a) {
        if (a == Long.MIN_VALUE) {
            throw new ArithmeticException("Overflow to represent absolute value of Long.MIN_VALUE");
        }
        return Math.abs(a);
    }

    public static int incrementExact(int a) {
        return Math.incrementExact(a);
    }

    public static long incrementExact(long a) {
        return Math.incrementExact(a);
    }

    public static int decrementExact(int a) {
        return Math.decrementExact(a);
    }

    public static long decrementExact(long a) {
        return Math.decrementExact(a);
    }

    public static int negateExact(int a) {
        return Math.negateExact(a);
    }

    public static long negateExact(long a) {
        return Math.negateExact(a);
    }

    public static int divideExact(int a, int b) {
        checkQuotient(a == Integer.MIN_VALUE && b == -1, "integer");
        return a / b;
    }

    public static long divideExact(long a, long b) {
        checkQuotient(a == Long.MIN_VALUE && b == -1, "long");
        return a / b;
    }

    public static int floorDivExact(int a, int b) {
        checkQuotient(a == Integer.MIN_VALUE && b == -1, "integer");
        return Math.floorDiv(a, b);
    }

    public static long floorDivExact(long a, long b) {
        checkQuotient(a == Long.MIN_VALUE && b == -1, "long");
        return Math.floorDiv(a, b);
    }

    public static int ceilDivExact(int a, int b) {
        checkQuotient(a == Integer.MIN_VALUE && b == -1, "integer");
        return ceilDiv(a, b);
    }

    public static long ceilDivExact(long a, long b) {
        checkQuotient(a == Long.MIN_VALUE && b == -1, "long");
        return ceilDiv(a, b);
    }

    public static int ceilDiv(int a, int b) {
        int quotient = a / b;
        return (a ^ b) >= 0 && quotient * b != a ? quotient + 1 : quotient;
    }

    public static long ceilDiv(long a, int b) {
        return ceilDiv(a, (long) b);
    }

    public static long ceilDiv(long a, long b) {
        long quotient = a / b;
        return (a ^ b) >= 0 && quotient * b != a ? quotient + 1 : quotient;
    }

    public static int ceilMod(int a, int b) {
        return a - ceilDiv(a, b) * b;
    }

    public static int ceilMod(long a, int b) {
        return (int) ceilMod(a, (long) b);
    }

    public static long ceilMod(long a, long b) {
        return a - ceilDiv(a, b) * b;
    }

    public static long floorDiv(long a, int b) {
        return Math.floorDiv(a, (long) b);
    }

    public static int floorMod(long a, int b) {
        return (int) Math.floorMod(a, (long) b);
    }

    public static long multiplyExact(long a, int b) {
        return Math.multiplyExact(a, (long) b);
    }

    public static long multiplyFull(int a, int b) {
        return (long) a * b;
    }

    public static long multiplyHigh(long a, long b) {
        return BigInteger.valueOf(a).multiply(BigInteger.valueOf(b)).shiftRight(64).longValue();
    }

    public static long unsignedMultiplyHigh(long a, long b) {
        return multiplyHigh(a, b) + (a >> 63 & b) + (b >> 63 & a);
    }

    public static double fma(double a, double b, double c) {
        if (!isFinite(a) || !isFinite(b) || a == 0 || b == 0) {
            return a * b + c;
        }
        if (!isFinite(c)) {
            return c; // a * b could become infinite on the way
        }
        BigDecimal product = new BigDecimal(a).multiply(new BigDecimal(b));
        // An exact zero has no sign as a BigDecimal.
        return c == 0 ? (product.signum() == 0 ? a * b + c : product.doubleValue())
                : product.add(new BigDecimal(c)).doubleValue();
    }

    public static float fma(float a, float b, float c) {
        double product = (double) a * b;
        if (!isFinite(product) || !isFinite(c) || product == 0) {
            return (float) (product + c);
        }
        return new BigDecimal(product).add(new BigDecimal(c)).floatValue();
    }

    private static boolean isFinite(double value) {
        return Math.abs(value) <= Double.MAX_VALUE;
    }

    private static void checkRange(boolean valid, Object min, Object max) {
        if (!valid) {
            throw new IllegalArgumentException(min + " > " + max);
        }
    }

    private static void checkQuotient(boolean overflow, String type) {
        if (overflow) {
            throw new ArithmeticException(type + " overflow");
        }
    }
}
