package dev.nyven.nyktos.downgrader;

/**
 * Something that cannot be converted.
 *
 * @param source     the class name, or the path in the input if it is not a class
 * @param member     the method or field, or {@code null} if the problem is the class or file itself
 * @param sourceFile the name of the source file, or {@code null} if unknown
 * @param line       the line in the source file, or 0 if unknown
 * @param message    what is wrong
 */
public record Problem(String source, String member, String sourceFile, int line, String message) {

    /**
     * Returns the problem in the form of a stack trace line, so that an IDE can link it.
     *
     * @return for example {@code a.Shop.sell(Shop.java:12): java.util.List.getFirst() needs Java 21}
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
