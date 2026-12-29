package org.praxisplatform.testkit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.praxisplatform.authz.host.metadata.AuthzHostPolicyBootstrapBuilder.AuthzHostPolicyBootstrapBundle;
import org.praxisplatform.authz.host.metadata.MetadataDtoGovernanceIntrospector;
import org.praxisplatform.authz.spi.AuthzPolicyBundleAssembler;
import org.praxisplatform.authz.spi.AuthzPolicyContributionContext;
import org.praxisplatform.authz.spi.DomainGovernanceAuthzPolicyMatrix;
import org.praxisplatform.testkit.authz.AuthzGateOptions;
import org.praxisplatform.testkit.fixtures.clean.workforce.internal.EmployeeModels;
import org.praxisplatform.testkit.fixtures.clean.workforce.internal.WorkforcePolicyContributor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PraxisAuthzConformanceGateTest {

    @Test
    void detectsUngovernedApiResourceAndAllowsExplicitExclusion(@TempDir Path tempDir) {
        ConformanceReport failing = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .sourceRoot(tempDir)
                .includeTests(true)
                .withAuthzGate(AuthzGateOptions.defaults()
                        .governedResourceKeys(Set.of("other.resource"))
                        .forbidRawVarMapsInPolicyContributors(false)
                        .requireGovernanceMatrixCheck(false))
                .evaluate();

        List<ConformanceViolation> authz001 = failing.violationsForRule("AUTHZ-001");
        assertFalse(authz001.isEmpty(), failing::formatSummary);
        assertTrue(authz001.get(0).message().contains("workforce.employees"), failing::formatSummary);

        ConformanceReport excluded = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .sourceRoot(tempDir)
                .includeTests(true)
                .withAuthzGate(AuthzGateOptions.defaults()
                        .governedResourceKeys(Set.of("other.resource"))
                        .excludeResourceKeys(Set.of("workforce.employees"))
                        .forbidRawVarMapsInPolicyContributors(false)
                        .requireGovernanceMatrixCheck(false))
                .evaluate();

        assertTrue(excluded.isPassed(), excluded::formatSummary);
    }

    @Test
    void failsClosedForAuthz001WhenBundleAndGovernedKeysAreBothMissing(@TempDir Path tempDir) {
        ConformanceReport withResource = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .sourceRoot(tempDir)
                .includeTests(true)
                .withAuthzGate(AuthzGateOptions.defaults()
                        .forbidRawVarMapsInPolicyContributors(false)
                        .requireGovernanceMatrixCheck(false))
                .evaluate();

        List<ConformanceViolation> authz001 = withResource.violationsForRule("AUTHZ-001");
        assertFalse(authz001.isEmpty(), withResource::formatSummary);
        assertTrue(authz001.stream().anyMatch(v ->
                        v.message().contains("workforce.employees")
                                && v.message().contains("neither AuthzGateOptions.bundle")),
                withResource::formatSummary);

        ConformanceReport emptyPackage = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.nonexistent")
                .sourceRoot(tempDir)
                .includeTests(true)
                .withAuthzGate(AuthzGateOptions.defaults()
                        .forbidRawVarMapsInPolicyContributors(false)
                        .requireGovernanceMatrixCheck(false))
                .evaluate();

        List<ConformanceViolation> emptyViolations = emptyPackage.violationsForRule("AUTHZ-001");
        assertTrue(emptyViolations.size() == 1, emptyPackage::formatSummary);
        assertTrue(emptyViolations.get(0).message().contains("neither AuthzGateOptions.bundle"),
                emptyPackage::formatSummary);
    }

    @Test
    void failsClosedForAuthz003WhenGovernanceMatrixSetWithoutBundle(@TempDir Path tempDir) {
        DomainGovernanceAuthzPolicyMatrix matrix =
                PraxisHostConformanceEndToEndTest.confidentialFinancialMatrix();

        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .sourceRoot(tempDir)
                .includeTests(true)
                .withAuthzGate(AuthzGateOptions.defaults()
                        .requireAllApiResourcesGoverned(false)
                        .forbidRawVarMapsInPolicyContributors(false)
                        .governanceMatrix(matrix)
                        .failIfAuthzUnavailable(true))
                .evaluate();

        List<ConformanceViolation> authz003 = report.violationsForRule("AUTHZ-003");
        assertTrue(authz003.size() == 1, report::formatSummary);
        assertTrue(authz003.get(0).message().contains("bundle(...) is null"), report::formatSummary);
    }

    @Test
    void detectsRawVarMapsInPolicySourcesAndIgnoresCommentsAndStrings(@TempDir Path tempDir) throws IOException {
        Path pkgDir = tempDir.resolve("com/example/authz");
        Files.createDirectories(pkgDir);
        Files.writeString(
                pkgDir.resolve("SamplePolicyContributor.java"),
                """
                package com.example.authz;
                import java.util.Collections;
                import java.util.Map;
                public class SamplePolicyContributor {
                    // Map.of("var", "commented.out") must be ignored
                    String doc = "Map.of(\\"var\\", \\"in.string\\")";
                    String block = \"\"\"
                            Collections.singletonMap("var", "in.textblock")
                            \"\"\";
                    Map<String, Object> bad1 = Map.of("var", "fact.salary");
                    Map<String, Object> bad2 = Collections.singletonMap("var", "subject.org");
                }
                """,
                StandardCharsets.UTF_8);

        ConformanceReport report = PraxisHostConformance
                .forBasePackage("com.example.authz")
                .sourceRoot(tempDir)
                .withAuthzGate(AuthzGateOptions.defaults()
                        .requireAllApiResourcesGoverned(false)
                        .requireGovernanceMatrixCheck(false))
                .evaluate();

        List<ConformanceViolation> authz002 = report.violationsForRule("AUTHZ-002");
        assertTrue(authz002.size() == 2, report::formatSummary);
        assertTrue(authz002.stream().anyMatch(v -> v.message().contains("Map.of")), report::formatSummary);
        assertTrue(authz002.stream().anyMatch(v -> v.message().contains("Collections.singletonMap")),
                report::formatSummary);
    }

    @Test
    void detectsGovernanceMatrixDriftViaAuthzHost015(@TempDir Path tempDir) {
        // Assemble bundle WITHOUT the governance matrix so CONFIDENTIAL_FINANCIAL salary is unmasked
        AuthzHostPolicyBootstrapBundle unprotectedBundle = AuthzPolicyBundleAssembler.assemble(
                AuthzPolicyContributionContext.forService("workforce-api"),
                List.of(new WorkforcePolicyContributor()),
                List.of(),
                new MetadataDtoGovernanceIntrospector());

        DomainGovernanceAuthzPolicyMatrix matrix =
                PraxisHostConformanceEndToEndTest.confidentialFinancialMatrix();

        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.clean")
                .sourceRoot(tempDir)
                .includeTests(true)
                .withAuthzGate(AuthzGateOptions.defaults()
                        .bundle(unprotectedBundle)
                        .governanceMatrix(matrix)
                        .responseDtoOverrides(java.util.Map.of(
                                "workforce.employees", EmployeeModels.EmployeeResponseDTO.class))
                        .forbidRawVarMapsInPolicyContributors(false)
                        .failIfAuthzUnavailable(true))
                .evaluate();

        List<ConformanceViolation> authz003 = report.violationsForRule("AUTHZ-003");
        assertFalse(authz003.isEmpty(), report::formatSummary);
        assertTrue(authz003.stream().anyMatch(v -> v.message().contains("AUTHZ-HOST-015")),
                report::formatSummary);
    }
}
