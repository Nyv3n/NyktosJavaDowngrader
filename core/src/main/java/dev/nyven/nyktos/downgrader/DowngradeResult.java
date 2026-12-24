package dev.nyven.nyktos.downgrader;

import java.util.List;

/**
 * The result of a run.
 *
 * @param problems everything that cannot be converted
 */
public record DowngradeResult(List<Problem> problems) {

    /**
     * Creates a result.
     *
     * @param problems everything that cannot be converted
     */
    public DowngradeResult {
        problems = List.copyOf(problems);
    }

    /**
     * Returns whether the output was written. It is not written if there is any problem.
     *
     * @return {@code true} if there are no problems
     */
    public boolean successful() {
        return problems.isEmpty();
    }
}
