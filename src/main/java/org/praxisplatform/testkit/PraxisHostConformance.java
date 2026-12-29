package org.praxisplatform.testkit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.praxisplatform.testkit.architecture.ModularSpiGateOptions;
import org.praxisplatform.testkit.architecture.PraxisModularSpiConformanceGate;
import org.praxisplatform.testkit.authz.AuthzGateOptions;
import org.praxisplatform.testkit.authz.PraxisAuthzConformanceGate;
import org.praxisplatform.testkit.metadata.MetadataGateOptions;
import org.praxisplatform.testkit.metadata.PraxisMetadataConformanceGate;
import org.praxisplatform.testkit.rules.PraxisRulesConformanceGate;
import org.praxisplatform.testkit.rules.RulesGateOptions;

/**
 * Fluent entry point combining Praxis metadata, optional authorization governance, and modular
 * SPI conformance gates into a single JUnit 5 assertion.
 *
 * <pre>{@code
 * PraxisHostConformance.forBasePackage("com.example.workforce")
 *     .sourceRoot(Path.of("src/main/java"))
 *     .withMetadataGate(MetadataGateOptions.defaults())
 *     .withAuthzGate(AuthzGateOptions.defaults())
 *     .withModularSpiGate(ModularSpiGateOptions.defaults())
 *     .verifyAll();
 * }</pre>
 */
public final class PraxisHostConformance {

    private final String basePackage;
    private Path sourceRoot = Path.of("src/main/java");
    private @Nullable Path testSourceRoot;
    private boolean includeTests;
    private @Nullable MetadataGateOptions metadataGateOptions;
    private @Nullable AuthzGateOptions authzGateOptions;
    private @Nullable RulesGateOptions rulesGateOptions;
    private @Nullable ModularSpiGateOptions modularSpiGateOptions;

    private PraxisHostConformance(String basePackage) {
        if (basePackage == null || basePackage.isBlank()) {
            throw new IllegalArgumentException("basePackage must not be blank");
        }
        this.basePackage = basePackage.trim();
    }

    /** Creates a conformance runner scanning {@code basePackage}. */
    public static PraxisHostConformance forBasePackage(String basePackage) {
        return new PraxisHostConformance(basePackage);
    }

    /** Sets the production Java source root used by filesystem checks (default {@code src/main/java}). */
    public PraxisHostConformance sourceRoot(Path sourceRoot) {
        this.sourceRoot = Objects.requireNonNull(sourceRoot, "sourceRoot is required");
        return this;
    }

    /** Sets an optional test Java source root used by wildcard/NullAway source checks. */
    public PraxisHostConformance testSourceRoot(@Nullable Path testSourceRoot) {
        this.testSourceRoot = testSourceRoot;
        return this;
    }

    /** Controls whether test classes under {@code basePackage} are imported (default {@code false}). */
    public PraxisHostConformance includeTests(boolean includeTests) {
        this.includeTests = includeTests;
        return this;
    }

    /** Enables {@link PraxisMetadataConformanceGate} with the supplied options. */
    public PraxisHostConformance withMetadataGate(MetadataGateOptions options) {
        this.metadataGateOptions = Objects.requireNonNull(options, "metadataGateOptions is required");
        return this;
    }

    /** Enables {@link PraxisAuthzConformanceGate} with the supplied options. */
    public PraxisHostConformance withAuthzGate(AuthzGateOptions options) {
        this.authzGateOptions = Objects.requireNonNull(options, "authzGateOptions is required");
        return this;
    }

    /** Enables {@link PraxisRulesConformanceGate} with the supplied options. */
    public PraxisHostConformance withRulesGate(RulesGateOptions options) {
        this.rulesGateOptions = Objects.requireNonNull(options, "rulesGateOptions is required");
        return this;
    }

    /** Enables {@link PraxisModularSpiConformanceGate} with the supplied options. */
    public PraxisHostConformance withModularSpiGate(ModularSpiGateOptions options) {
        this.modularSpiGateOptions = Objects.requireNonNull(options, "modularSpiGateOptions is required");
        return this;
    }

    /** Executes all enabled gates and returns the aggregated immutable {@link ConformanceReport}. */
    public ConformanceReport evaluate() {
        ClassFileImporter importer = includeTests
                ? new ClassFileImporter()
                : new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        JavaClasses classes = importer.importPackages(basePackage);

        List<ConformanceReport> reports = new ArrayList<>();
        if (metadataGateOptions != null) {
            reports.add(PraxisMetadataConformanceGate.evaluate(basePackage, classes, metadataGateOptions));
        }
        if (authzGateOptions != null) {
            reports.add(PraxisAuthzConformanceGate.evaluate(
                    basePackage, sourceRoot, classes, authzGateOptions));
        }
        if (rulesGateOptions != null) {
            reports.add(PraxisRulesConformanceGate.evaluate(basePackage, rulesGateOptions));
        }
        if (modularSpiGateOptions != null) {
            reports.add(PraxisModularSpiConformanceGate.evaluate(
                    basePackage, sourceRoot, testSourceRoot, classes, modularSpiGateOptions));
        }
        return ConformanceReport.merge(reports);
    }

    /** Executes all enabled gates and throws {@link AssertionError} if any violation is found. */
    public void verifyAll() {
        evaluate().assertPassed();
    }
}
