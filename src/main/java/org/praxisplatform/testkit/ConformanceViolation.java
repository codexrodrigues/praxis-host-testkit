package org.praxisplatform.testkit;

import java.util.Objects;

/**
 * Actionable finding emitted by any {@code praxis-host-testkit} conformance gate.
 *
 * @param ruleId canonical rule identifier (e.g. {@code "META-003"}, {@code "AUTHZ-001"}, {@code "ARCH-002"})
 * @param pillar gate pillar name ({@code "metadata"}, {@code "authz"}, or {@code "architecture"})
 * @param location offending class, field, method, or source file location
 * @param message concise description of the violated invariant
 * @param remediation actionable instruction explaining how to fix the violation
 */
public record ConformanceViolation(
        String ruleId,
        String pillar,
        String location,
        String message,
        String remediation
) {
    public ConformanceViolation {
        Objects.requireNonNull(ruleId, "ruleId is required");
        Objects.requireNonNull(pillar, "pillar is required");
        Objects.requireNonNull(location, "location is required");
        Objects.requireNonNull(message, "message is required");
        Objects.requireNonNull(remediation, "remediation is required");
    }

    /** Formats this violation as a single readable multi-field diagnostic line. */
    public String format() {
        return "[" + ruleId + "] (" + pillar + ") " + location + " — " + message
                + " | Fix: " + remediation;
    }
}
