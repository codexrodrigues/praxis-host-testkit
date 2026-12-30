package org.praxisplatform.testkit;

import java.io.IOException;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.praxisplatform.testkit.architecture.ModularSpiGateOptions;
import org.praxisplatform.testkit.fixtures.arch.helpers.HelperContributorFixtures;
import org.praxisplatform.testkit.fixtures.arch.inherited.InheritedContributorFixtures;
import org.praxisplatform.testkit.fixtures.broken.arch.alpha.internal.AlphaInternalSecret;
import org.praxisplatform.testkit.fixtures.broken.arch.beta.BetaCrossModuleCaller;
import org.praxisplatform.testkit.fixtures.broken.arch.bootstrap.BadBootstrapRef;
import org.praxisplatform.testkit.fixtures.broken.arch.contributors.MissingComponentContributor;
import org.praxisplatform.testkit.fixtures.broken.arch.platform.BadPlatformRef;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PraxisModularSpiConformanceGateTest {

    @Test
    void detectsCrossModuleInternalAccessAndAllowsPackageExclusion() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.broken.arch")
                .includeTests(true)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .excludeRuleIds(Set.of("ARCH-002", "ARCH-003", "ARCH-004", "ARCH-005")))
                .evaluate();

        List<ConformanceViolation> arch001 = report.violationsForRule("ARCH-001");
        assertFalse(arch001.isEmpty(), report::formatSummary);
        assertTrue(arch001.stream().anyMatch(v ->
                        v.location().equals(BetaCrossModuleCaller.class.getName())
                                && v.message().contains(AlphaInternalSecret.class.getName())),
                report::formatSummary);

        ConformanceReport excluded = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.broken.arch")
                .includeTests(true)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .excludeRuleIds(Set.of("ARCH-002", "ARCH-003", "ARCH-004", "ARCH-005"))
                        .excludeClasses(Set.of(BetaCrossModuleCaller.class.getName())))
                .evaluate();
        assertTrue(excluded.isPassed(), excluded::formatSummary);
    }

    @Test
    void detectsPlatformAndBootstrapDomainDependencies() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.broken.arch")
                .includeTests(true)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .excludeRuleIds(Set.of("ARCH-001", "ARCH-003", "ARCH-004", "ARCH-005")))
                .evaluate();

        List<ConformanceViolation> arch002 = report.violationsForRule("ARCH-002");
        assertTrue(arch002.stream().anyMatch(v -> v.location().equals(BadPlatformRef.class.getName())),
                report::formatSummary);
        assertTrue(arch002.stream().anyMatch(v -> v.location().equals(BadBootstrapRef.class.getName())),
                report::formatSummary);
    }

    @Test
    void detectsContributorConventionViolationsAndDuplicateOrder() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage("org.praxisplatform.testkit.fixtures.broken.arch.contributors")
                .includeTests(true)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .excludeRuleIds(Set.of("ARCH-001", "ARCH-002", "ARCH-004", "ARCH-005")))
                .evaluate();

        List<ConformanceViolation> arch003 = report.violationsForRule("ARCH-003");
        assertTrue(arch003.stream().anyMatch(v ->
                        v.location().equals(MissingComponentContributor.class.getName())
                                && v.message().contains("@Component")),
                report::formatSummary);
        assertTrue(arch003.stream().anyMatch(v -> v.message().contains("@Configuration")),
                report::formatSummary);
        assertTrue(arch003.stream().anyMatch(v -> v.message().contains("@Bean")),
                report::formatSummary);
        assertTrue(arch003.stream().anyMatch(v -> v.message().contains("Duplicate @Order")),
                report::formatSummary);
    }

    @Test
    void detectsMissingNullMarkedNullAwaySuppressionAndWildcardImports(@TempDir Path tempDir)
            throws IOException {
        Path pkgDir = tempDir.resolve("com/example/hygiene");
        Files.createDirectories(pkgDir);
        Files.writeString(
                pkgDir.resolve("LeakyClass.java"),
                """
                package com.example.hygiene;
                import java.util.*;
                @SuppressWarnings("NullAway")
                public class LeakyClass {
                    List<String> items = List.of();
                }
                """,
                StandardCharsets.UTF_8);

        ConformanceReport report = PraxisHostConformance
                .forBasePackage("com.example.hygiene")
                .sourceRoot(tempDir)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .enforceInternalIsolation(false)
                        .enforcePlatformAndBootstrapIsolation(false)
                        .enforceContributorConventions(false)
                        .requireNullMarkedPackages(true)
                        .forbidNullAwaySuppressions(true)
                        .forbidWildcardImports(true))
                .evaluate();

        List<ConformanceViolation> arch004 = report.violationsForRule("ARCH-004");
        assertTrue(arch004.stream().anyMatch(v -> v.message().contains("@NullMarked")), report::formatSummary);
        assertTrue(arch004.stream().anyMatch(v -> v.message().contains("NullAway")), report::formatSummary);

        List<ConformanceViolation> arch005 = report.violationsForRule("ARCH-005");
        assertTrue(arch005.stream().anyMatch(v -> v.message().contains("java.util.*")), report::formatSummary);

        ConformanceReport excludedPkg = PraxisHostConformance
                .forBasePackage("com.example.hygiene")
                .sourceRoot(tempDir)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .enforceInternalIsolation(false)
                        .enforcePlatformAndBootstrapIsolation(false)
                        .enforceContributorConventions(false)
                        .requireNullMarkedPackages(true)
                        .forbidNullAwaySuppressions(true)
                        .forbidWildcardImports(true)
                        .excludePackages(Set.of("com.example.hygiene")))
                .evaluate();
        assertTrue(excludedPkg.isPassed(), excludedPkg::formatSummary);
    }

    @Test
    void ignoresWildcardImportsAndNullAwaySuppressionsInsideStringsAndTextBlocks(@TempDir Path tempDir)
            throws IOException {
        Path pkgDir = tempDir.resolve("com/example/strings");
        Files.createDirectories(pkgDir);
        Files.writeString(
                pkgDir.resolve("package-info.java"),
                """
                @NullMarked
                package com.example.strings;
                import org.jspecify.annotations.NullMarked;
                """,
                StandardCharsets.UTF_8);
        Files.writeString(
                pkgDir.resolve("FixtureDoc.java"),
                """
                package com.example.strings;
                public class FixtureDoc {
                    String sampleImport = "import java.util.*;";
                    String sampleSuppress = "@SuppressWarnings(\\"NullAway\\")";
                    String sampleBlock = \"\"\"
                            import java.io.*;
                            @SuppressWarnings("NullAway")
                            \"\"\";
                }
                """,
                StandardCharsets.UTF_8);

        ConformanceReport report = PraxisHostConformance
                .forBasePackage("com.example.strings")
                .sourceRoot(tempDir)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .enforceInternalIsolation(false)
                        .enforcePlatformAndBootstrapIsolation(false)
                        .enforceContributorConventions(false)
                        .requireNullMarkedPackages(true)
                        .forbidNullAwaySuppressions(true)
                        .forbidWildcardImports(true))
                .evaluate();

        assertTrue(report.isPassed(), report::formatSummary);
    }

    @Test
    void supportsMetaAnnotationsForContributorComponentOrderAndConfiguration() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(MetaAnnotationFixtures.class.getPackageName())
                .includeTests(true)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .excludeRuleIds(Set.of("ARCH-001", "ARCH-002", "ARCH-004", "ARCH-005"))
                        .contributorInterfaces(Set.of(MetaAnnotationFixtures.MetaSpi.class)))
                .evaluate();

        List<ConformanceViolation> arch003 = report.violationsForRule("ARCH-003");
        assertTrue(arch003.stream().noneMatch(v ->
                        v.location().contains("ValidServiceContributor")),
                report::formatSummary);
        assertTrue(arch003.stream().anyMatch(v ->
                        v.location().contains("BootConfigContributor")
                                && v.message().contains("@Configuration")),
                report::formatSummary);
    }

    public static final class MetaAnnotationFixtures {
        private MetaAnnotationFixtures() {
        }

        public interface MetaSpi {
        }

        @Retention(RetentionPolicy.RUNTIME)
        @Order(42)
        public @interface OrderedContributor {
        }

        @Service
        @OrderedContributor
        public static class ValidServiceContributor implements MetaSpi {
        }

        @SpringBootConfiguration
        @Order(43)
        public static class BootConfigContributor implements MetaSpi {
        }
    }

    @Test
    void ignoresPlainAndMarkerOnlyContributorHelpersByDefaultAndSupportsOptInSuffixMode() {
        ConformanceReport defaultReport = PraxisHostConformance
                .forBasePackage(HelperContributorFixtures.class.getPackageName())
                .includeTests(true)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .excludeRuleIds(Set.of("ARCH-001", "ARCH-002", "ARCH-004", "ARCH-005")))
                .evaluate();

        List<ConformanceViolation> arch003 = defaultReport.violationsForRule("ARCH-003");
        assertTrue(arch003.stream().noneMatch(v -> v.location().endsWith("$PlainHelperContributor")),
                defaultReport::formatSummary);
        assertTrue(arch003.stream().noneMatch(v -> v.location().endsWith("$ComparableOnlyHelperContributor")),
                defaultReport::formatSummary);
        assertTrue(arch003.stream().noneMatch(v -> v.location().endsWith("$MarkerOnlyHelperContributor")),
                defaultReport::formatSummary);
        assertTrue(arch003.stream().noneMatch(v -> v.location().endsWith("$FirstSpiContributor")),
                defaultReport::formatSummary);
        assertTrue(arch003.stream().noneMatch(v -> v.location().endsWith("$SecondSpiContributor")),
                defaultReport::formatSummary);
        assertTrue(arch003.stream().anyMatch(v ->
                        v.location().endsWith("$MissingComponentRealSpiContributor")
                                && v.message().contains("@Component")),
                defaultReport::formatSummary);

        ConformanceReport suffixOnlyReport = PraxisHostConformance
                .forBasePackage(HelperContributorFixtures.class.getPackageName())
                .includeTests(true)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .excludeRuleIds(Set.of("ARCH-001", "ARCH-002", "ARCH-004", "ARCH-005"))
                        .matchContributorsBySuffixOnly(true))
                .evaluate();

        List<ConformanceViolation> suffixViolations = suffixOnlyReport.violationsForRule("ARCH-003");
        assertTrue(suffixViolations.stream().anyMatch(v -> v.location().endsWith("$PlainHelperContributor")),
                suffixOnlyReport::formatSummary);
        assertTrue(suffixViolations.stream().anyMatch(v -> v.location().endsWith("$ComparableOnlyHelperContributor")),
                suffixOnlyReport::formatSummary);
        assertTrue(suffixViolations.stream().anyMatch(v -> v.location().endsWith("$MarkerOnlyHelperContributor")),
                suffixOnlyReport::formatSummary);
    }

    @Test
    void detectsSpiContributorsInheritingSpiInterfaceFromSuperclass() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(InheritedContributorFixtures.class.getPackageName())
                .includeTests(true)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .excludeRuleIds(Set.of("ARCH-001", "ARCH-002", "ARCH-004", "ARCH-005")))
                .evaluate();

        List<ConformanceViolation> arch003 = report.violationsForRule("ARCH-003");
        assertTrue(arch003.stream().anyMatch(v ->
                        v.location().endsWith("$ChildMissingComponentContributor")
                                && v.message().contains("@Component")),
                report::formatSummary);
        assertTrue(arch003.stream().anyMatch(v ->
                        v.location().endsWith("$ChildMissingComponentContributor")
                                && v.message().contains("@Order")),
                report::formatSummary);
        assertTrue(arch003.stream().anyMatch(v ->
                        (v.location().endsWith("$ChildValidContributor")
                                || v.location().endsWith("$SiblingDuplicateOrderContributor"))
                                && v.message().contains("Duplicate @Order(55)")),
                report::formatSummary);
        assertTrue(arch003.stream().anyMatch(v ->
                        v.location().endsWith("$ChildExternalBaseContributor")
                                && v.message().contains("@Component")),
                report::formatSummary);
    }

    @Test
    void configuredContributorInterfacesIgnoreUnrelatedSuffixHelpersAndExcludeMarkerInterfacesFromFamilies() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(HelperContributorFixtures.class.getPackageName())
                .includeTests(true)
                .withModularSpiGate(ModularSpiGateOptions.defaults()
                        .excludeRuleIds(Set.of("ARCH-001", "ARCH-002", "ARCH-004", "ARCH-005"))
                        .contributorInterfaces(Set.of(
                                HelperContributorFixtures.SpiAlpha.class,
                                HelperContributorFixtures.SpiBeta.class)))
                .evaluate();

        List<ConformanceViolation> arch003 = report.violationsForRule("ARCH-003");
        assertTrue(arch003.stream().noneMatch(v -> v.location().endsWith("$PlainHelperContributor")),
                report::formatSummary);
        assertTrue(arch003.stream().noneMatch(v -> v.location().endsWith("$MissingComponentRealSpiContributor")),
                report::formatSummary);
        assertTrue(arch003.stream().noneMatch(v -> v.location().endsWith("$FirstSpiContributor")),
                report::formatSummary);
        assertTrue(arch003.stream().noneMatch(v -> v.location().endsWith("$SecondSpiContributor")),
                report::formatSummary);
        assertTrue(report.isPassed(), report::formatSummary);
    }
}
