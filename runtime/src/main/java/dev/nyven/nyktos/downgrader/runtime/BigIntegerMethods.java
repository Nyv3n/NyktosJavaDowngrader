package dev.nyven.nyktos.downgrader.runtime;

import java.math.BigInteger;

/** Replacements for {@link BigInteger}. */
@Replaces("java.math.BigInteger")
public final class BigIntegerMethods {

    private BigIntegerMethods() {
    }

    public static BigInteger TWO() {
        return BigInteger.valueOf(2);
    }

    public static BigInteger parallelMultiply(BigInteger self, BigInteger other) {
        return self.multiply(other);
    }

    public static BigInteger sqrt(BigInteger self) {
        if (self.signum() < 0) {
            throw new ArithmeticException("Negative BigInteger");
        }
        if (self.signum() == 0) {
            return BigInteger.ZERO;
        }
        // Newton's method: starts too high and decreases until it reaches the root.
        BigInteger root = BigInteger.ONE.shiftLeft((self.bitLength() + 1) / 2);
        while (true) {
            BigInteger next = root.add(self.divide(root)).shiftRight(1);
            if (next.compareTo(root) >= 0) {
                return root;
            }
            root = next;
        }
    }

    public static BigInteger[] sqrtAndRemainder(BigInteger self) {
        BigInteger root = sqrt(self);
        return new BigInteger[] {root, self.subtract(root.multiply(root))};
    }
}
