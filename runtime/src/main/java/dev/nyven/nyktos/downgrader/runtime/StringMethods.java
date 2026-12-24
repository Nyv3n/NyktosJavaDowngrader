package dev.nyven.nyktos.downgrader.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Replacements for {@link String}. */
@Replaces("java.lang.String")
public final class StringMethods {

    private StringMethods() {
    }

    public static boolean isBlank(String self) {
        return firstNonBlank(self) == self.length();
    }

    public static Stream<String> lines(String self) {
        return splitLines(self).stream();
    }

    public static String strip(String self) {
        int start = firstNonBlank(self);
        return start == self.length() ? "" : self.substring(start, lastNonBlank(self));
    }

    public static String stripLeading(String self) {
        return self.substring(firstNonBlank(self));
    }

    public static String stripTrailing(String self) {
        return self.substring(0, lastNonBlank(self));
    }

    public static String repeat(String self, int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count is negative: " + count);
        }
        long length = (long) self.length() * count;
        if (length > Integer.MAX_VALUE) {
            throw new OutOfMemoryError("Required length exceeds implementation limit");
        }
        StringBuilder result = new StringBuilder((int) length);
        for (int i = 0; i < count; i++) {
            result.append(self);
        }
        return result.toString();
    }

    public static String formatted(String self, Object... arguments) {
        return String.format(self, arguments);
    }

    public static <R> R transform(String self, Function<? super String, ? extends R> function) {
        return function.apply(self);
    }

    public static String indent(String self, int count) {
        if (self.isEmpty()) {
            return "";
        }
        if (count == Integer.MIN_VALUE) {
            return indent(self, -Integer.MAX_VALUE); // it has no positive counterpart
        }
        StringBuilder result = new StringBuilder();
        String spaces = repeat(" ", Math.max(0, count));
        for (String line : splitLines(self)) {
            int cut = count >= 0 ? 0 : Math.min(-count, firstNonBlank(line));
            result.append(spaces).append(line, cut, line.length()).append('\n');
        }
        return result.toString();
    }

    public static String stripIndent(String self) {
        if (self.isEmpty()) {
            return "";
        }
        char lastChar = self.charAt(self.length() - 1);
        boolean endsWithLine = lastChar == '\n' || lastChar == '\r';
        List<String> lines = splitLines(self);
        int indent = endsWithLine ? 0 : Integer.MAX_VALUE;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            // The last line counts even if it is blank: it is the one with the closing quotes.
            if (!isBlank(line) || i == lines.size() - 1) {
                indent = Math.min(indent, firstNonBlank(line));
            }
        }
        int cut = indent;
        return lines.stream()
                .map(line -> isBlank(line) ? "" : stripTrailing(line.substring(cut)))
                .collect(Collectors.joining("\n", "", endsWithLine ? "\n" : ""));
    }

    public static String translateEscapes(String self) {
        StringBuilder result = new StringBuilder(self.length());
        int i = 0;
        while (i < self.length()) {
            char c = self.charAt(i++);
            if (c != '\\') {
                result.append(c);
                continue;
            }
            char escape = i < self.length() ? self.charAt(i++) : 0;
            switch (escape) {
                case 'b': result.append('\b'); break;
                case 'f': result.append('\f'); break;
                case 'n': result.append('\n'); break;
                case 'r': result.append('\r'); break;
                case 's': result.append(' '); break;
                case 't': result.append('\t'); break;
                case '\'': case '"': case '\\': result.append(escape); break;
                case '\n': break;
                case '\r':
                    if (i < self.length() && self.charAt(i) == '\n') {
                        i++;
                    }
                    break;
                case '0': case '1': case '2': case '3': case '4': case '5': case '6': case '7':
                    int end = Math.min(self.length(), i + (escape <= '3' ? 2 : 1));
                    int code = escape - '0';
                    while (i < end && self.charAt(i) >= '0' && self.charAt(i) <= '7') {
                        code = code * 8 + self.charAt(i++) - '0';
                    }
                    result.append((char) code);
                    break;
                default:
                    throw new IllegalArgumentException(String.format("Invalid escape sequence: \\%c \\\\u%04X",
                            escape, (int) escape));
            }
        }
        return result.toString();
    }

    public static int indexOf(String self, int character, int start, int end) {
        ObjectsMethods.checkFromToIndex(start, end, self.length(), StringIndexOutOfBoundsException::new);
        return self.substring(0, end).indexOf(character, start);
    }

    public static int indexOf(String self, String text, int start, int end) {
        Objects.requireNonNull(text);
        ObjectsMethods.checkFromToIndex(start, end, self.length(), StringIndexOutOfBoundsException::new);
        return self.substring(0, end).indexOf(text, start);
    }

    public static String[] splitWithDelimiters(String self, String regex, int limit) {
        return PatternMethods.splitWithDelimiters(Pattern.compile(regex), self, limit);
    }

    private static List<String> splitLines(String text) {
        List<String> lines = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n' || c == '\r') {
                lines.add(text.substring(start, i));
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                start = i + 1;
            }
        }
        if (start < text.length()) {
            lines.add(text.substring(start));
        }
        return lines;
    }

    private static int firstNonBlank(String text) {
        int i = 0;
        while (i < text.length()) {
            int c = text.codePointAt(i);
            if (!Character.isWhitespace(c)) {
                break;
            }
            i += Character.charCount(c);
        }
        return i;
    }

    private static int lastNonBlank(String text) {
        int i = text.length();
        while (i > 0) {
            int c = text.codePointBefore(i);
            if (!Character.isWhitespace(c)) {
                break;
            }
            i -= Character.charCount(c);
        }
        return i;
    }
}
