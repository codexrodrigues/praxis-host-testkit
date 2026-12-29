package org.praxisplatform.testkit.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.praxisplatform.testkit.ConformanceReport;
import org.praxisplatform.testkit.ConformanceViolation;
import org.springframework.util.ClassUtils;

/**
 * Optional conformance gate validating {@code praxis-rules-engine} bundles assembled from
 * {@code RuleSetBundleContributor} implementations:
 * <ul>
 *   <li><b>{@code RULES-001}:</b> uniqueness of {@code contributorId}, {@code ruleSetKey},
 *       executor {@code implementationKey}, and trimmed {@code errorCode}; absence of orphan
 *       {@code RuleSetDidacticMetadata}; and clean {@code RuleDecisionPlan} compilation via
 *       {@code RuleSetBundleAssembler}</li>
 *   <li><b>{@code RULES-002}:</b> optional requirement for {@code RuleSetDidacticMetadata}
 *       (and optional non-empty {@code scenarios}) on every registered rule set</li>
 * </ul>
 */
public final class PraxisRulesConformanceGate {

    private static final String PILLAR = "rules";
    private static final String ASSEMBLER_CLASS =
            "org.praxisplatform.rules.spi.RuleSetBundleAssembler";

    private PraxisRulesConformanceGate() {
    }

    /** Returns {@code true} when optional {@code praxis-rules-engine} classes are available. */
    public static boolean isRulesEngineAvailable() {
        return ClassUtils.isPresent(
                ASSEMBLER_CLASS, PraxisRulesConformanceGate.class.getClassLoader());
    }

    /** Evaluates rules bundle conformance against the contributors configured in {@code options}. */
    public static ConformanceReport evaluate(String basePackage, RulesGateOptions options) {
        Objects.requireNonNull(basePackage, "basePackage is required");
        Objects.requireNonNull(options, "options is required");

        List<ConformanceViolation> violations = new ArrayList<>();
        if (!isRulesEngineAvailable()) {
            if (options.failIfRulesEngineUnavailable()) {
                violations.add(new ConformanceViolation(
                        "RULES-000", PILLAR, basePackage,
                        "praxis-rules-engine is not available on the test classpath.",
                        "Add io.github.codexrodrigues:praxis-rules-engine (<scope>test</scope>) or disable failIfRulesEngineUnavailable."));
            }
            return new ConformanceReport(violations);
        }

        if (options.isRuleEnabled("RULES-001")
                && options.requireAtLeastOneContributor()
                && options.contributors().isEmpty()) {
            violations.add(new ConformanceViolation(
                    "RULES-001", PILLAR, basePackage,
                    "requireAtLeastOneContributor is enabled, but no RuleSetBundleContributor was provided.",
                    "Pass contributors via RulesGateOptions.contributor(...) / contributors(...), or disable requireAtLeastOneContributor(false)."));
            return new ConformanceReport(violations);
        }

        RulesClasspathBridge.evaluate(basePackage, options, violations);
        return new ConformanceReport(violations);
    }
}
