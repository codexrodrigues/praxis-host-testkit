package org.praxisplatform.testkit;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.praxisplatform.authz.host.metadata.AuthzHostPolicyBootstrapBuilder.AuthzHostPolicyBootstrapBundle;
import org.praxisplatform.authz.host.metadata.MetadataDtoGovernanceIntrospector;
import org.praxisplatform.authz.spi.AuthzPolicyBundleAssembler;
import org.praxisplatform.authz.spi.AuthzPolicyContributionContext;
import org.praxisplatform.authz.spi.DomainGovernanceAuthzPolicyMatrix;
import org.praxisplatform.authz.spi.DomainGovernanceAuthzPolicyMatrix.GovernanceTierMatcher;
import org.praxisplatform.authz.spi.DomainGovernanceAuthzPolicyMatrix.MaskTemplate;
import org.praxisplatform.authz.spi.DomainGovernanceAuthzPolicyMatrix.TierRule;
import org.praxisplatform.testkit.architecture.ModularSpiGateOptions;
import org.praxisplatform.testkit.authz.AuthzGateOptions;
import org.praxisplatform.testkit.authz.PraxisAuthzConformanceGate;
import org.praxisplatform.testkit.fixtures.clean.workforce.internal.WorkforcePolicyContributor;
import org.praxisplatform.testkit.metadata.MetadataGateOptions;
import org.praxisplatform.testkit.rules.RulesGateOptions;
import org.praxisplatform.uischema.annotation.DomainGovernancePreset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PraxisHostConformanceEndToEndTest {

    static DomainGovernanceAuthzPolicyMatrix confidentialFinancialMatrix() {
        return DomainGovernanceAuthzPolicyMatrix.builder()
                .tier(TierRule.builder(
                                "confidential-financial",
                                GovernanceTierMatcher.forPreset(DomainGovernancePreset.CONFIDENTIAL_FINANCIAL))
                        .unmaskRoles("ROLE_COMPENSATION_ADMIN")
                        .defaultMask(MaskTemplate.redactConstant("***"))
                        .denyUnprivilegedSearchPredicates(true)
                        .build())
                .build();
    }

    @Test
    void cleanModularApplicationPassesAllThreeConformanceGates() {
        assertTrue(PraxisAuthzConformanceGate.isAuthzStarterAvailable());

        DomainGovernanceAuthzPolicyMatrix matrix = confidentialFinancialMatrix();
        AuthzHostPolicyBootstrapBundle bundle = AuthzPolicyBundleAssembler.assemble(
                AuthzPolicyContributionContext.forService("workforce-api"),
                List.of(new WorkforcePolicyContributor()),
                List.of(),
                new MetadataDtoGovernanceIntrospector(),
                matrix);

        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .sourceRoot(Path.of("src/test/java"))
                .testSourceRoot(Path.of("src/test/java"))
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .requireResourceIdentityOnAllResources(true))
                .withAuthzGate(AuthzGateOptions.defaults()
                        .bundle(bundle)
                        .governanceMatrix(matrix)
                        .failIfAuthzUnavailable(true))
                .withRulesGate(RulesGateOptions.defaults()
                        .contributor(PraxisRulesConformanceGateTest.cleanContributor())
                        .requireDidacticMetadata(true)
                        .failIfRulesEngineUnavailable(true))
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .requireNullMarkedPackages(true)
                        .forbidNullAwaySuppressions(true)
                        .forbidWildcardImports(true))
                .evaluate();

        assertTrue(report.isPassed(), report::formatSummary);
        assertEquals(0, report.violationCount());
        assertEquals("PRAXIS HOST CONFORMANCE PASSED: 0 violations.", report.formatSummary());
        report.assertPassed();
    }

    @Test
    void reportFailsClosedAndFormatsDeterministically() {
        ConformanceViolation first = new ConformanceViolation(
                "META-004", "metadata", "B", "Second by location", "Fix B");
        ConformanceViolation second = new ConformanceViolation(
                "ARCH-001", "architecture", "A", "First by pillar", "Fix A");

        ConformanceReport report = new ConformanceReport(List.of(first, second));
        assertEquals(2, report.violationCount());
        assertEquals("ARCH-001", report.violations().get(0).ruleId());
        assertEquals("META-004", report.violations().get(1).ruleId());
        assertEquals(1, report.violationsForPillar("metadata").size());
        assertEquals(1, report.violationsForRule("ARCH-001").size());

        AssertionError error = assertThrows(AssertionError.class, report::assertPassed);
        assertTrue(error.getMessage().contains("PRAXIS HOST CONFORMANCE FAILED: 2 violation(s):"));
        assertTrue(error.getMessage().contains("[ARCH-001]"));
        assertTrue(error.getMessage().contains("[META-004]"));
    }
}
