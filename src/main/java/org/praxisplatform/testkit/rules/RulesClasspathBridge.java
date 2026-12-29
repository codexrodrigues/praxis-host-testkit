package org.praxisplatform.testkit.rules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.praxisplatform.rules.runtime.RuleBindingExecutor;
import org.praxisplatform.rules.spi.AssembledRuleSetBundle;
import org.praxisplatform.rules.spi.RuleSetBundleAssembler;
import org.praxisplatform.rules.spi.RuleSetBundleContributor;
import org.praxisplatform.rules.spi.RuleSetDidacticMetadata;
import org.praxisplatform.rules.spi.RuleSetRegistration;
import org.praxisplatform.rules.violation.RuleErrorDescriptor;
import org.praxisplatform.testkit.ConformanceViolation;

/**
 * Package-private isolation bridge encapsulating all optional {@code praxis-rules-engine} types
 * so {@link PraxisRulesConformanceGate} never throws {@link NoClassDefFoundError} when the rules
 * engine is absent from the test classpath.
 */
final class RulesClasspathBridge {

    private static final String PILLAR = "rules";

    private RulesClasspathBridge() {
    }

    static void evaluate(
            String basePackage,
            RulesGateOptions options,
            List<ConformanceViolation> violations
    ) {
        List<RuleSetBundleContributor> typedContributors = new ArrayList<>();
        for (Object raw : options.contributors()) {
            if (!(raw instanceof RuleSetBundleContributor contributor)) {
                throw new IllegalArgumentException(
                        "RulesGateOptions.contributor(...) must be a RuleSetBundleContributor, got: "
                                + raw.getClass().getName());
            }
            typedContributors.add(contributor);
        }

        if (typedContributors.isEmpty()) {
            return;
        }

        boolean hasPrecheckFailure = false;
        if (options.isRuleEnabled("RULES-001")) {
            hasPrecheckFailure = runContributorPreChecks(typedContributors, options, violations);
        }

        if (hasPrecheckFailure) {
            return;
        }

        AssembledRuleSetBundle bundle;
        try {
            bundle = RuleSetBundleAssembler.create().assemble(typedContributors);
        } catch (RuntimeException ex) {
            if (options.isRuleEnabled("RULES-001")) {
                String detail = ex.getMessage() == null || ex.getMessage().isBlank()
                        ? ex.getClass().getSimpleName()
                        : ex.getMessage();
                violations.add(new ConformanceViolation(
                        "RULES-001", PILLAR, basePackage,
                        "RuleSetBundleAssembler failed to compile rule bundle: " + detail,
                        "Fix the rule set definition, executor registration, DAG dependencies, or JSON Logic expression."));
            }
            return;
        }

        if (options.isRuleEnabled("RULES-001")) {
            for (String ruleSetKey : bundle.registrations().keySet()) {
                if (options.excludedRuleSetKeys().contains(ruleSetKey)) {
                    continue;
                }
                if (bundle.findPlan(ruleSetKey).isEmpty()) {
                    violations.add(new ConformanceViolation(
                            "RULES-001", PILLAR, ruleSetKey,
                            "Registered rule set '" + ruleSetKey + "' has no compiled RuleDecisionPlan.",
                            "Ensure RuleSetBundleAssembler compiles every contributed RuleSetRegistration cleanly."));
                }
            }
        }

        if (options.isRuleEnabled("RULES-002") && options.requireDidacticMetadata()) {
            for (String ruleSetKey : bundle.registrations().keySet()) {
                if (options.excludedRuleSetKeys().contains(ruleSetKey)) {
                    continue;
                }
                var didactic = bundle.findDidacticMetadata(ruleSetKey);
                if (didactic.isEmpty()) {
                    violations.add(new ConformanceViolation(
                            "RULES-002", PILLAR, ruleSetKey,
                            "Rule set '" + ruleSetKey + "' is missing required RuleSetDidacticMetadata.",
                            "Provide RuleSetDidacticMetadata via RuleSetRegistration.withDidacticMetadata(...) or contributeDidacticMetadata()."));
                } else if (options.requireNonEmptyDidacticScenarios()
                        && didactic.get().scenarios().isEmpty()) {
                    violations.add(new ConformanceViolation(
                            "RULES-002", PILLAR, ruleSetKey,
                            "Rule set '" + ruleSetKey + "' declares RuleSetDidacticMetadata with no didactic scenarios.",
                            "Add at least one RuleDidacticScenario illustrating expected inputs and decisions."));
                }
            }
        }
    }

    private static boolean runContributorPreChecks(
            List<RuleSetBundleContributor> contributors,
            RulesGateOptions options,
            List<ConformanceViolation> violations
    ) {
        int before = violations.size();
        Map<String, String> seenContributorIds = new LinkedHashMap<>();
        Map<String, String> seenRuleSetKeys = new LinkedHashMap<>();
        Map<String, String> seenExecutorKeys = new LinkedHashMap<>();
        Map<String, String> seenErrorCodes = new LinkedHashMap<>();
        Set<String> declaredRuleSetKeys = new LinkedHashSet<>();
        List<Map.Entry<String, String>> contributedDidacticEntries = new ArrayList<>();

        for (RuleSetBundleContributor contributor : contributors) {
            String contributorName = contributor.getClass().getName();
            String contributorId = contributor.contributorId() == null ? "" : contributor.contributorId().trim();
            if (!contributorId.isEmpty()) {
                String existing = seenContributorIds.putIfAbsent(contributorId, contributorName);
                if (existing != null) {
                    violations.add(new ConformanceViolation(
                            "RULES-001", PILLAR, contributorName,
                            "Duplicate contributorId '" + contributorId + "' (already declared by " + existing + ").",
                            "Return a unique stable contributorId() from every RuleSetBundleContributor."));
                }
            }

            List<RuleSetRegistration> registrations = contributor.contributeRuleSets();
            if (registrations != null) {
                for (RuleSetRegistration registration : registrations) {
                    if (registration == null || registration.ruleSetKey() == null) {
                        continue;
                    }
                    String key = registration.ruleSetKey().trim();
                    declaredRuleSetKeys.add(key);
                    if (options.excludedRuleSetKeys().contains(key)) {
                        continue;
                    }
                    String existing = seenRuleSetKeys.putIfAbsent(key, contributorName);
                    if (existing != null) {
                        violations.add(new ConformanceViolation(
                                "RULES-001", PILLAR, contributorName,
                                "Duplicate ruleSetKey '" + key + "' (already registered by " + existing + ").",
                                "Assign a unique ruleSetKey per contributed RuleSetRegistration."));
                    }
                }
            }

            List<RuleBindingExecutor> executors = contributor.contributeExecutors();
            if (executors != null) {
                for (RuleBindingExecutor executor : executors) {
                    if (executor == null || executor.implementationKey() == null) {
                        continue;
                    }
                    String implKey = executor.implementationKey().trim();
                    String existing = seenExecutorKeys.putIfAbsent(implKey, contributorName);
                    if (existing != null) {
                        violations.add(new ConformanceViolation(
                                "RULES-001", PILLAR, contributorName,
                                "Duplicate executor implementationKey '" + implKey + "' (already registered by "
                                        + existing + ").",
                                "Assign a unique implementationKey per contributed RuleBindingExecutor."));
                    }
                }
            }

            Map<String, RuleErrorDescriptor> errorCatalog = contributor.contributeErrorCatalog();
            if (errorCatalog != null) {
                for (String rawCode : errorCatalog.keySet()) {
                    String code = rawCode == null ? "" : rawCode.trim();
                    if (code.isEmpty()) {
                        violations.add(new ConformanceViolation(
                                "RULES-001", PILLAR, contributorName,
                                "Error catalog contains a blank errorCode key.",
                                "Use non-blank unique error codes in contributeErrorCatalog()."));
                        continue;
                    }
                    String existing = seenErrorCodes.putIfAbsent(code, contributorName);
                    if (existing != null) {
                        violations.add(new ConformanceViolation(
                                "RULES-001", PILLAR, contributorName,
                                "Duplicate errorCode '" + code + "' in error catalog (already registered by "
                                        + existing + ").",
                                "Assign a unique errorCode per RuleErrorDescriptor across contributors."));
                    }
                }
            }

            Map<String, RuleSetDidacticMetadata> didacticMap = contributor.contributeDidacticMetadata();
            if (didacticMap != null) {
                for (String rawKey : didacticMap.keySet()) {
                    String key = rawKey == null ? "" : rawKey.trim();
                    contributedDidacticEntries.add(Map.entry(key, contributorName));
                }
            }
        }

        for (Map.Entry<String, String> entry : contributedDidacticEntries) {
            String key = entry.getKey();
            if (options.excludedRuleSetKeys().contains(key)) {
                continue;
            }
            if (!declaredRuleSetKeys.contains(key)) {
                violations.add(new ConformanceViolation(
                        "RULES-001", PILLAR, entry.getValue(),
                        "Orphan RuleSetDidacticMetadata for unknown ruleSetKey '" + key + "'.",
                        "Match contributeDidacticMetadata() keys to a registered RuleSetRegistration.ruleSetKey()."));
            }
        }

        return violations.size() > before;
    }
}
