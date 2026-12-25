package dev.nyven.nyktos.downgrader;

import java.util.List;

/**
 * The result of a conversion.
 *
 * @param problems what could not be converted
 */
public record DowngradeResult(List<Problem> problems) {

    /**
     * Creates a result.
     *
     * @param problems what could not be converted
     */
    public DowngradeResult {
        problems = List.copyOf(problems);
    }

    /** {@return whether the output was written, which is only the case without problems} */
    public boolean successful() {
        return problems.isEmpty();
    }
}
