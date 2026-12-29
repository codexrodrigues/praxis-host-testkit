package org.praxisplatform.testkit;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.praxisplatform.rules.contract.DecisionAggregationPolicy;
import org.praxisplatform.rules.contract.DecisionBinding;
import org.praxisplatform.rules.contract.DecisionSlot;
import org.praxisplatform.rules.contract.DecisionSource;
import org.praxisplatform.rules.contract.DecisionStage;
import org.praxisplatform.rules.contract.OverridePolicy;
import org.praxisplatform.rules.contract.RuleDecision;
import org.praxisplatform.rules.contract.RuleExecutorRef;
import org.praxisplatform.rules.contract.RuleExecutorResult;
import org.praxisplatform.rules.contract.RuleExecutorType;
import org.praxisplatform.rules.contract.RuleFailPolicy;
import org.praxisplatform.rules.contract.RuleRuntimeCompatibility;
import org.praxisplatform.rules.contract.RuleSetDefinition;
import org.praxisplatform.rules.contract.RuleSetRef;
import org.praxisplatform.rules.contract.SlotCardinality;
import org.praxisplatform.rules.runtime.RuleBindingExecutor;
import org.praxisplatform.rules.runtime.RuleExecutorContext;
import org.praxisplatform.rules.spi.RuleSetBundleContributor;
import org.praxisplatform.rules.spi.RuleSetDidacticMetadata;
import org.praxisplatform.rules.spi.RuleSetRegistration;
import org.praxisplatform.rules.violation.RuleErrorDescriptor;
import org.praxisplatform.testkit.rules.PraxisRulesConformanceGate;
import org.praxisplatform.testkit.rules.RulesGateOptions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PraxisRulesConformanceGateTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    static RuleSetRegistration sampleRegistration(String ruleSetKey, RuleExecutorRef executorRef) {
        RuleSetRef ref = new RuleSetRef("workforce", "employees", ruleSetKey, "validate", 1);
        DecisionSlot slot = new DecisionSlot(
                "eligibility",
                DecisionStage.DOMAIN_DECISION,
                SlotCardinality.SINGLE,
                OverridePolicy.RESTRICT_ONLY,
                DecisionAggregationPolicy.SINGLE_RESULT,
                null,
                List.of());
        boolean isJava = executorRef.type() == RuleExecutorType.JAVA;
        DecisionBinding binding = new DecisionBinding(
                "check_active",
                "eligibility",
                DecisionSource.PRODUCT,
                null,
                executorRef,
                List.of(),
                10,
                true,
                isJava ? null : RuleDecision.DENY,
                isJava ? null : "EMP_INACTIVE",
                List.of("employee.active"),
                null);
        RuleSetDefinition definition = RuleSetDefinition.withInferredRoots(
                ref,
                List.of(slot),
                List.of(binding),
                RuleRuntimeCompatibility.current(),
                RuleFailPolicy.FAIL_CLOSED);
        return RuleSetRegistration.of(definition);
    }

    static RuleSetDidacticMetadata sampleDidactic() {
        return RuleSetDidacticMetadata.builder(
                        "Employee eligibility",
                        "Checks whether an employee is active before processing.")
                .build();
    }

    static RuleSetBundleContributor cleanContributor() {
        return new RuleSetBundleContributor() {
            @Override
            public String contributorId() {
                return "workforce-clean-rules";
            }

            @Override
            public List<RuleSetRegistration> contributeRuleSets() {
                var expr = MAPPER.createObjectNode();
                expr.put("var", "employee.active");
                return List.of(sampleRegistration("workforce.eligibility", RuleExecutorRef.jsonLogic(expr))
                        .withDidacticMetadata(sampleDidactic()));
            }
        };
    }

    @Test
    void cleanContributorPassesRules001AndRules002() {
        assertTrue(PraxisRulesConformanceGate.isRulesEngineAvailable());

        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .withRulesGate(RulesGateOptions.defaults()
                        .contributor(cleanContributor())
                        .requireDidacticMetadata(true)
                        .failIfRulesEngineUnavailable(true))
                .evaluate();

        assertTrue(report.isPassed(), report::formatSummary);
    }

    @Test
    void emptyContributorsFailClosedWhenRequired() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .withRulesGate(RulesGateOptions.defaults())
                .evaluate();

        List<ConformanceViolation> rules001 = report.violationsForRule("RULES-001");
        assertEquals(1, rules001.size(), report::formatSummary);
        assertTrue(rules001.get(0).message().contains("no RuleSetBundleContributor"), report::formatSummary);
    }

    @Test
    void detectsDuplicateContributorRuleSetExecutorErrorCodeAndOrphanDidactic() {
        RuleBindingExecutor executor = new RuleBindingExecutor() {
            @Override
            public String implementationKey() {
                return "workforce:dup.executor";
            }

            @Override
            public String implementationVersion() {
                return "1.0.0";
            }

            @Override
            public RuleExecutorResult evaluate(RuleExecutorContext context) {
                return RuleExecutorResult.allow();
            }
        };
        RuleErrorDescriptor err = new RuleErrorDescriptor(
                "DUP_ERR", "status", "Erro duplicado", "workforce.employees", "VALIDATION");
        var expr = MAPPER.createObjectNode().put("var", "employee.active");

        RuleSetBundleContributor first = new RuleSetBundleContributor() {
            @Override public String contributorId() { return "dup-id"; }
            @Override public List<RuleSetRegistration> contributeRuleSets() {
                return List.of(sampleRegistration("dup.ruleset", RuleExecutorRef.jsonLogic(expr)));
            }
            @Override public List<RuleBindingExecutor> contributeExecutors() { return List.of(executor); }
            @Override public Map<String, RuleErrorDescriptor> contributeErrorCatalog() {
                return Map.of("DUP_ERR", err);
            }
            @Override public Map<String, RuleSetDidacticMetadata> contributeDidacticMetadata() {
                return Map.of("orphan.ruleset", sampleDidactic());
            }
        };

        RuleSetBundleContributor second = new RuleSetBundleContributor() {
            @Override public String contributorId() { return "dup-id"; }
            @Override public List<RuleSetRegistration> contributeRuleSets() {
                return List.of(sampleRegistration("dup.ruleset", RuleExecutorRef.jsonLogic(expr)));
            }
            @Override public List<RuleBindingExecutor> contributeExecutors() { return List.of(executor); }
            @Override public Map<String, RuleErrorDescriptor> contributeErrorCatalog() {
                return Map.of(" DUP_ERR ", err);
            }
        };

        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .withRulesGate(RulesGateOptions.defaults()
                        .contributors(List.of(first, second)))
                .evaluate();

        List<ConformanceViolation> rules001 = report.violationsForRule("RULES-001");
        assertTrue(rules001.stream().anyMatch(v -> v.message().contains("Duplicate contributorId")), report::formatSummary);
        assertTrue(rules001.stream().anyMatch(v -> v.message().contains("Duplicate ruleSetKey")), report::formatSummary);
        assertTrue(rules001.stream().anyMatch(v -> v.message().contains("Duplicate executor implementationKey")), report::formatSummary);
        assertTrue(rules001.stream().anyMatch(v -> v.message().contains("Duplicate errorCode")), report::formatSummary);
        assertTrue(rules001.stream().anyMatch(v -> v.message().contains("Orphan RuleSetDidacticMetadata")), report::formatSummary);
    }

    @Test
    void detectsFailedRuleDecisionPlanCompilation() {
        RuleSetBundleContributor brokenPlanContributor = new RuleSetBundleContributor() {
            @Override
            public String contributorId() {
                return "broken-plan";
            }

            @Override
            public List<RuleSetRegistration> contributeRuleSets() {
                return List.of(sampleRegistration(
                        "workforce.broken",
                        RuleExecutorRef.java("workforce:missing.executor", "1.0.0")));
            }
        };

        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .withRulesGate(RulesGateOptions.defaults()
                        .contributor(brokenPlanContributor))
                .evaluate();

        List<ConformanceViolation> rules001 = report.violationsForRule("RULES-001");
        assertFalse(rules001.isEmpty(), report::formatSummary);
        assertTrue(rules001.get(0).message().contains("workforce:missing.executor")
                || rules001.get(0).message().contains("compile"), report::formatSummary);
    }

    @Test
    void enforcesOptionalDidacticMetadataAndAllowsExclusion() {
        RuleSetBundleContributor noDidactic = new RuleSetBundleContributor() {
            @Override
            public String contributorId() {
                return "no-didactic";
            }

            @Override
            public List<RuleSetRegistration> contributeRuleSets() {
                var expr = MAPPER.createObjectNode().put("var", "employee.active");
                return List.of(sampleRegistration("workforce.nodidactic", RuleExecutorRef.jsonLogic(expr)));
            }
        };

        ConformanceReport failing = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .withRulesGate(RulesGateOptions.defaults()
                        .contributor(noDidactic)
                        .requireDidacticMetadata(true))
                .evaluate();

        List<ConformanceViolation> rules002 = failing.violationsForRule("RULES-002");
        assertEquals(1, rules002.size(), failing::formatSummary);
        assertTrue(rules002.get(0).message().contains("RuleSetDidacticMetadata"), failing::formatSummary);

        ConformanceReport excluded = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .withRulesGate(RulesGateOptions.defaults()
                        .contributor(noDidactic)
                        .requireDidacticMetadata(true)
                        .excludeRuleSetKeys(Set.of("workforce.nodidactic")))
                .evaluate();

        assertTrue(excluded.isPassed(), excluded::formatSummary);
    }
}
