package dev.nyven.nyktos.downgrader.runtime;

/** Replacements for {@link Float}: the 16 bit format with 5 exponent and 10 fraction bits. */
@Replaces("java.lang.Float")
public final class FloatMethods {

    private FloatMethods() {
    }

    public static float float16ToFloat(short value) {
        int sign = (value & 0x8000) << 16;
        int exponent = value >> 10 & 0x1F;
        int fraction = value & 0x3FF;
        if (exponent == 0x1F) {
            return Float.intBitsToFloat(sign | 0x7F800000 | fraction << 13);
        }
        if (exponent == 0) {
            float magnitude = fraction * 0x1p-24f;
            return sign == 0 ? magnitude : -magnitude;
        }
        return Float.intBitsToFloat(sign | exponent + 112 << 23 | fraction << 13);
    }

    public static short floatToFloat16(float value) {
        int bits = Float.floatToRawIntBits(value);
        int sign = bits >>> 16 & 0x8000;
        if (Float.isNaN(value)) {
            int fraction = bits & 0x7FFFFF;
            // Every bit of the fraction must have an effect, as in the original.
            return (short) (sign | 0x7C00 | fraction >> 13 | fraction >> 4 & 0x1FF | fraction & 0xF);
        }
        float magnitude = Math.abs(value);
        if (magnitude >= 65520f) {
            return (short) (sign | 0x7C00);
        }
        if (magnitude < 0x1p-14f) {
            return (short) (sign | (int) Math.rint(magnitude * 0x1p24));
        }
        int exponent = Math.getExponent(magnitude);
        int fraction = (int) Math.rint(magnitude * Math.scalb(1.0, 10 - exponent)) - 1024;
        return (short) (sign | (exponent + 15 << 10) + fraction);
    }
}
