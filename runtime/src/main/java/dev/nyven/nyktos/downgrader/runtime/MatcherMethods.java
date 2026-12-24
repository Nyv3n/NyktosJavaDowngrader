package dev.nyven.nyktos.downgrader.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.stream.Stream;

/** Replacements for {@link Matcher}. */
@Replaces("java.util.regex.Matcher")
public final class MatcherMethods {

    private MatcherMethods() {
    }

    public static Matcher appendReplacement(Matcher self, StringBuilder target, String replacement) {
        StringBuffer buffer = new StringBuffer();
        self.appendReplacement(buffer, replacement);
        target.append(buffer);
        return self;
    }

    public static StringBuilder appendTail(Matcher self, StringBuilder target) {
        return target.append(self.appendTail(new StringBuffer()));
    }

    public static String replaceAll(Matcher self, Function<MatchResult, String> replacer) {
        Objects.requireNonNull(replacer);
        self.reset();
        StringBuffer result = new StringBuffer();
        while (self.find()) {
            self.appendReplacement(result, replacer.apply(self));
        }
        return self.appendTail(result).toString();
    }

    public static String replaceFirst(Matcher self, Function<MatchResult, String> replacer) {
        Objects.requireNonNull(replacer);
        self.reset();
        StringBuffer result = new StringBuffer();
        if (self.find()) {
            self.appendReplacement(result, replacer.apply(self));
        }
        return self.appendTail(result).toString();
    }

    @Difference("Finds all matches at once.")
    public static Stream<MatchResult> results(Matcher self) {
        List<MatchResult> results = new ArrayList<>();
        while (self.find()) {
            results.add(self.toMatchResult());
        }
        return results.stream();
    }

    public static boolean hasMatch(Matcher self) {
        try {
            self.start();
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }
}
