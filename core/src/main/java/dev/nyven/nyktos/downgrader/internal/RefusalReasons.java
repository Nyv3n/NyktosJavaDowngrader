package dev.nyven.nyktos.downgrader.internal;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** The rules of {@code refused.txt}: why something has no replacement. */
final class RefusalReasons {

    private final Map<String, String> exact = new HashMap<>();
    private final Map<Pattern, String> patterns = new LinkedHashMap<>();

    RefusalReasons() throws IOException {
        String text;
        try (InputStream content = RefusalReasons.class.getResourceAsStream("/refused.txt")) {
            text = new String(content.readAllBytes(), StandardCharsets.UTF_8);
        }
        text.lines().filter(line -> !line.isBlank() && !line.startsWith("#")).forEach(line -> {
            String rule = line.substring(0, line.indexOf(" = "));
            String reason = line.substring(rule.length() + " = ".length());
            if (rule.contains("*")) {
                patterns.put(Pattern.compile("\\Q" + rule.replace("*", "\\E.*\\Q") + "\\E"), reason);
            } else {
                exact.put(rule, reason);
            }
        });
    }

    /** Returns the reason of a rule for exactly this member, or {@code null}. */
    String findExact(String owner, String member) {
        return exact.get(owner + '.' + member);
    }

    /** Returns the reason for a class, or for a member in the form {@code class.member}. */
    String find(String name) {
        String reason = exact.get(name);
        if (reason != null) {
            return reason;
        }
        for (Map.Entry<Pattern, String> rule : patterns.entrySet()) {
            if (rule.getKey().matcher(name).matches()) {
                return rule.getValue();
            }
        }
        throw new IllegalStateException("No rule in refused.txt matches " + name);
    }
}
