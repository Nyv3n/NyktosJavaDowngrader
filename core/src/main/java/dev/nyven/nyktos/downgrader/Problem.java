package dev.nyven.nyktos.downgrader;

/**
 * Something that cannot be converted.
 *
 * @param source     the class, or the path of any other file
 * @param member     the method or field, or {@code null}
 * @param sourceFile the source file, or {@code null} if unknown
 * @param line       the line number, or 0 if unknown
 * @param message    the description
 */
public record Problem(String source, String member, String sourceFile, int line, String message) {

    /**
     * Formats the problem like a stack trace line, so IDEs can link to it.
     *
     * @return e.g. {@code a.Shop.sell(Shop.java:12): java.util.List.getFirst() needs Java 21}
     */
    @Override
    public String toString() {
        StringBuilder text = new StringBuilder(source);
        if (member != null) {
            text.append('.').append(member);
        }
        if (sourceFile != null) {
            text.append('(').append(sourceFile);
            if (line > 0) {
                text.append(':').append(line);
            }
            text.append(')');
        }
        return text.append(": ").append(message).toString();
    }
}
