package org.praxisplatform.testkit;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Immutable aggregated result across one or more {@code praxis-host-testkit} conformance gates.
 */
public final class ConformanceReport {

    private final List<ConformanceViolation> violations;

    public ConformanceReport(List<ConformanceViolation> violations) {
        Objects.requireNonNull(violations, "violations is required");
        this.violations = violations.stream()
                .sorted(Comparator.comparing(ConformanceViolation::pillar)
                        .thenComparing(ConformanceViolation::ruleId)
                        .thenComparing(ConformanceViolation::location)
                        .thenComparing(ConformanceViolation::message))
                .toList();
    }

    /** Returns an empty passing report. */
    public static ConformanceReport empty() {
        return new ConformanceReport(List.of());
    }

    /** Merges multiple reports deterministically into one immutable report. */
    public static ConformanceReport merge(List<ConformanceReport> reports) {
        Objects.requireNonNull(reports, "reports is required");
        return new ConformanceReport(
                reports.stream().flatMap(report -> report.violations().stream()).toList()
        );
    }

    /** Returns all recorded violations in deterministic sorted order. */
    public List<ConformanceViolation> violations() {
        return violations;
    }

    /** Returns {@code true} when zero violations were found. */
    public boolean isPassed() {
        return violations.isEmpty();
    }

    /** Returns the total number of violations. */
    public int violationCount() {
        return violations.size();
    }

    /** Filters violations matching {@code ruleId}. */
    public List<ConformanceViolation> violationsForRule(String ruleId) {
        Objects.requireNonNull(ruleId, "ruleId is required");
        return violations.stream().filter(v -> ruleId.equals(v.ruleId())).toList();
    }

    /** Filters violations matching {@code pillar}. */
    public List<ConformanceViolation> violationsForPillar(String pillar) {
        Objects.requireNonNull(pillar, "pillar is required");
        return violations.stream().filter(v -> pillar.equals(v.pillar())).toList();
    }

    /** Renders a formatted human-readable summary of all findings. */
    public String formatSummary() {
        if (violations.isEmpty()) {
            return "PRAXIS HOST CONFORMANCE PASSED: 0 violations.";
        }
        String header = "PRAXIS HOST CONFORMANCE FAILED: " + violations.size() + " violation(s):";
        String body = violations.stream()
                .map(v -> "  - " + v.format())
                .collect(Collectors.joining(System.lineSeparator()));
        return header + System.lineSeparator() + body;
    }

    /**
     * Fails closed by throwing {@link AssertionError} when any violation is present.
     */
    public void assertPassed() {
        if (!violations.isEmpty()) {
            throw new AssertionError(formatSummary());
        }
    }
}
