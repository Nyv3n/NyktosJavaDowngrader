package dev.nyven.nyktos.downgrader.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Replacements for {@link Pattern}. */
@Replaces("java.util.regex.Pattern")
public final class PatternMethods {

    private PatternMethods() {
    }

    public static Predicate<String> asMatchPredicate(Pattern self) {
        return text -> self.matcher(text).matches();
    }

    public static String[] splitWithDelimiters(Pattern self, CharSequence text, int limit) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        int matches = 0;
        Matcher matcher = self.matcher(text);
        while ((limit <= 0 || matches < limit - 1) && matcher.find()) {
            if (matcher.end() == 0) {
                continue; // an empty match at the start gives no empty part
            }
            parts.add(text.subSequence(start, matcher.start()).toString());
            parts.add(matcher.group());
            start = matcher.end();
            matches++;
        }
        if (matches == 0) {
            return new String[] {text.toString()};
        }
        parts.add(text.subSequence(start, text.length()).toString());
        int size = parts.size();
        if (limit == 0) {
            while (size > 0 && parts.get(size - 1).isEmpty()) {
                size--;
            }
        }
        return parts.subList(0, size).toArray(new String[0]);
    }
}
