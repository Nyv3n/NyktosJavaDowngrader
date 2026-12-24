package dev.nyven.nyktos.downgrader.runtime;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

/** Replaces {@code java.util.HexFormat}. */
@ReplacesType("java.util.HexFormat")
public final class HexFormat {

    private static final HexFormat PLAIN = new HexFormat("", "", "", false);

    private final String delimiter;
    private final String prefix;
    private final String suffix;
    private final boolean upperCase;

    private HexFormat(String delimiter, String prefix, String suffix, boolean upperCase) {
        this.delimiter = Objects.requireNonNull(delimiter, "delimiter");
        this.prefix = Objects.requireNonNull(prefix, "prefix");
        this.suffix = Objects.requireNonNull(suffix, "suffix");
        this.upperCase = upperCase;
    }

    public static HexFormat of() {
        return PLAIN;
    }

    public static HexFormat ofDelimiter(String delimiter) {
        return new HexFormat(delimiter, "", "", false);
    }

    public HexFormat withDelimiter(String delimiter) {
        return new HexFormat(delimiter, prefix, suffix, upperCase);
    }

    public HexFormat withPrefix(String prefix) {
        return new HexFormat(delimiter, prefix, suffix, upperCase);
    }

    public HexFormat withSuffix(String suffix) {
        return new HexFormat(delimiter, prefix, suffix, upperCase);
    }

    public HexFormat withUpperCase() {
        return new HexFormat(delimiter, prefix, suffix, true);
    }

    public HexFormat withLowerCase() {
        return new HexFormat(delimiter, prefix, suffix, false);
    }

    public String delimiter() {
        return delimiter;
    }

    public String prefix() {
        return prefix;
    }

    public String suffix() {
        return suffix;
    }

    public boolean isUpperCase() {
        return upperCase;
    }

    public String formatHex(byte[] bytes) {
        return formatHex(bytes, 0, bytes.length);
    }

    public String formatHex(byte[] bytes, int from, int to) {
        return formatHex(new StringBuilder(), bytes, from, to).toString();
    }

    public <A extends Appendable> A formatHex(A out, byte[] bytes) {
        return formatHex(out, bytes, 0, bytes.length);
    }

    public <A extends Appendable> A formatHex(A out, byte[] bytes, int from, int to) {
        Objects.requireNonNull(out, "out");
        ObjectsMethods.checkFromToIndex(from, to, bytes.length);
        try {
            for (int i = from; i < to; i++) {
                if (i > from) {
                    out.append(delimiter);
                }
                out.append(prefix).append(toHighHexDigit(bytes[i])).append(toLowHexDigit(bytes[i])).append(suffix);
            }
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException(e.getMessage(), e);
        }
    }

    public byte[] parseHex(CharSequence text) {
        return parseHex(text, 0, text.length());
    }

    public byte[] parseHex(CharSequence text, int from, int to) {
        ObjectsMethods.checkFromToIndex(from, to, text.length());
        if (from == to) {
            return new byte[0];
        }
        int valueLength = prefix.length() + 2 + suffix.length();
        int step = valueLength + delimiter.length();
        int length = to - from + delimiter.length();
        if (length % step != 0) {
            throw new IllegalArgumentException("string is incorrect length: " + (to - from));
        }
        byte[] bytes = new byte[length / step];
        int position = from;
        for (int i = 0; i < bytes.length; i++) {
            position = skip(text, position, i == 0 ? "" : delimiter);
            position = skip(text, position, prefix);
            bytes[i] = (byte) fromHexDigits(text, position, position + 2);
            position = skip(text, position + 2, suffix);
        }
        return bytes;
    }

    public byte[] parseHex(char[] text, int from, int to) {
        ObjectsMethods.checkFromToIndex(from, to, text.length);
        return parseHex(new String(text, from, to - from));
    }

    private static int skip(CharSequence text, int position, String expected) {
        int end = position + expected.length();
        if (!text.subSequence(position, end).toString().equals(expected)) {
            throw new IllegalArgumentException("found: \"" + text.subSequence(position, end) + "\", expected: \""
                    + expected + "\", index: " + position);
        }
        return end;
    }

    public char toLowHexDigit(int value) {
        char digit = Character.forDigit(value & 0xF, 16);
        return upperCase ? Character.toUpperCase(digit) : digit;
    }

    public char toHighHexDigit(int value) {
        return toLowHexDigit(value >> 4);
    }

    public <A extends Appendable> A toHexDigits(A out, byte value) {
        Objects.requireNonNull(out, "out");
        try {
            out.append(toHexDigits(value));
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException(e.getMessage(), e);
        }
    }

    public String toHexDigits(byte value) {
        return toHexDigits(value, 2);
    }

    public String toHexDigits(char value) {
        return toHexDigits(value, 4);
    }

    public String toHexDigits(short value) {
        return toHexDigits(value, 4);
    }

    public String toHexDigits(int value) {
        return toHexDigits(value, 8);
    }

    public String toHexDigits(long value) {
        return toHexDigits(value, 16);
    }

    public String toHexDigits(long value, int digits) {
        if (digits < 0 || digits > 16) {
            throw new IllegalArgumentException("number of digits: " + digits);
        }
        char[] text = new char[digits];
        for (int i = 0; i < digits; i++) {
            text[digits - 1 - i] = toLowHexDigit((int) (value >>> 4 * i));
        }
        return new String(text);
    }

    public static boolean isHexDigit(int character) {
        return character >= '0' && character <= '9' || character >= 'a' && character <= 'f'
                || character >= 'A' && character <= 'F';
    }

    public static int fromHexDigit(int character) {
        if (!isHexDigit(character)) {
            throw new NumberFormatException("not a hexadecimal digit: \"" + (char) character + "\" = " + character);
        }
        return Character.digit(character, 16);
    }

    public static int fromHexDigits(CharSequence text) {
        return fromHexDigits(text, 0, text.length());
    }

    public static int fromHexDigits(CharSequence text, int from, int to) {
        return (int) fromDigits(text, from, to, 8);
    }

    public static long fromHexDigitsToLong(CharSequence text) {
        return fromHexDigitsToLong(text, 0, text.length());
    }

    public static long fromHexDigitsToLong(CharSequence text, int from, int to) {
        return fromDigits(text, from, to, 16);
    }

    private static long fromDigits(CharSequence text, int from, int to, int limit) {
        ObjectsMethods.checkFromToIndex(from, to, text.length());
        if (to - from > limit) {
            throw new IllegalArgumentException("string is empty or contains more than " + limit
                    + " characters: " + text.subSequence(from, to));
        }
        long value = 0;
        for (int i = from; i < to; i++) {
            value = value << 4 | fromHexDigit(text.charAt(i));
        }
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof HexFormat)) {
            return false;
        }
        HexFormat other = (HexFormat) o;
        return upperCase == other.upperCase && delimiter.equals(other.delimiter) && prefix.equals(other.prefix)
                && suffix.equals(other.suffix);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hash(delimiter, prefix, suffix) + Boolean.hashCode(upperCase);
    }

    @Override
    public String toString() {
        return "uppercase: " + upperCase + ", delimiter: \"" + delimiter + "\", prefix: \"" + prefix
                + "\", suffix: \"" + suffix + "\"";
    }
}
