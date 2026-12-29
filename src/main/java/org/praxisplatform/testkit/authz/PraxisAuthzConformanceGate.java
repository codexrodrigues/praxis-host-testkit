package org.praxisplatform.testkit.authz;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.praxisplatform.testkit.ConformanceReport;
import org.praxisplatform.testkit.ConformanceViolation;
import org.praxisplatform.testkit.JavaSourceScanner;
import org.praxisplatform.uischema.annotation.ApiResource;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.util.ClassUtils;

/**
 * Conformance gate verifying OPA authorization governance across Praxis hosts:
 * <ul>
 *   <li><b>{@code AUTHZ-001}:</b> 100% {@code @ApiResource} {@code resourceKey} coverage against
 *       governed policy bundle/keys</li>
 *   <li><b>{@code AUTHZ-002}:</b> bans raw {@code Map.of("var", ...)} / {@code Collections.singletonMap("var", ...)}
 *       inside {@code *PolicyContributor.java} and {@code *PolicySupport.java} in favor of
 *       {@code OpaPolicyExpressions}</li>
 *   <li><b>{@code AUTHZ-003}:</b> integrates with {@code AuthzHostReadinessReviewer.reviewGovernanceMatrixDrift}
 *       ({@code AUTHZ-HOST-015}) when {@code praxis-authz-starter} is on the test classpath</li>
 * </ul>
 */
public final class PraxisAuthzConformanceGate {

    private static final String PILLAR = "authz";
    private static final String AUTHZ_REVIEWER_CLASS =
            "org.praxisplatform.authz.host.metadata.AuthzHostReadinessReviewer";
    private static final Pattern RAW_VAR_MAP_PATTERN = Pattern.compile(
            "(?:Map\\.of|Collections\\.singletonMap)\\s*\\(\\s*\"var\"");

    private PraxisAuthzConformanceGate() {
    }

    /** Returns {@code true} when optional {@code praxis-authz-starter} classes are available. */
    public static boolean isAuthzStarterAvailable() {
        return ClassUtils.isPresent(
                AUTHZ_REVIEWER_CLASS, PraxisAuthzConformanceGate.class.getClassLoader());
    }

    /** Evaluates authorization conformance rules against {@code basePackage}. */
    public static ConformanceReport evaluate(
            String basePackage,
            Path sourceRoot,
            JavaClasses classes,
            AuthzGateOptions options
    ) {
        Objects.requireNonNull(basePackage, "basePackage is required");
        Objects.requireNonNull(sourceRoot, "sourceRoot is required");
        Objects.requireNonNull(classes, "classes is required");
        Objects.requireNonNull(options, "options is required");

        List<ConformanceViolation> violations = new ArrayList<>();
        boolean authzAvailable = isAuthzStarterAvailable();

        if (!authzAvailable && options.failIfAuthzUnavailable()) {
            violations.add(new ConformanceViolation(
                    "AUTHZ-000", PILLAR, basePackage,
                    "praxis-authz-starter is not available on the test classpath.",
                    "Add io.github.codexrodrigues:praxis-authz-starter (<scope>test</scope>) or disable failIfAuthzUnavailable."));
            return new ConformanceReport(violations);
        }

        // AUTHZ-002: source-level raw JSON Logic var map ban (works with or without authz starter)
        if (options.isRuleEnabled("AUTHZ-002") && options.forbidRawVarMapsInPolicyContributors()) {
            checkRawVarMaps(basePackage, sourceRoot, options, violations);
        }

        // AUTHZ-001: 100% @ApiResource resourceKey coverage (fail-closed when bundle/keys are missing)
        if (options.isRuleEnabled("AUTHZ-001") && options.requireAllApiResourcesGoverned()) {
            Set<String> governed = new LinkedHashSet<>(options.governedResourceKeys());
            if (options.bundle() != null && authzAvailable) {
                governed.addAll(AuthzClasspathBridge.extractGovernedResourceKeys(options.bundle()));
            }
            boolean noGovernanceSource = options.bundle() == null && governed.isEmpty();
            int inspectedResources = 0;
            int excludedResources = 0;

            for (JavaClass javaClass : classes) {
                if (javaClass.isInterface() || javaClass.isAnnotation() || javaClass.isEnum()) {
                    continue;
                }
                Class<?> reflected = loadClass(javaClass);
                if (reflected == null || isExcludedClass(reflected, options)) {
                    continue;
                }
                ApiResource apiResource =
                        AnnotatedElementUtils.findMergedAnnotation(reflected, ApiResource.class);
                if (apiResource == null) {
                    continue;
                }
                String key = apiResource.resourceKey() == null ? "" : apiResource.resourceKey().trim();
                if (key.isEmpty()) {
                    continue;
                }
                if (options.excludedResourceKeys().contains(key)) {
                    excludedResources++;
                    continue;
                }
                inspectedResources++;
                if (noGovernanceSource) {
                    violations.add(new ConformanceViolation(
                            "AUTHZ-001", PILLAR, reflected.getName(),
                            "@ApiResource(resourceKey = \"" + key
                                    + "\") cannot be verified because neither AuthzGateOptions.bundle(...) nor governedResourceKeys(...) was provided.",
                            "Provide an AuthzHostPolicyBootstrapBundle via AuthzGateOptions.bundle(...) or explicit governedResourceKeys(...), or exclude '"
                                    + key + "' via excludeResourceKeys."));
                } else if (!governed.contains(key)) {
                    violations.add(new ConformanceViolation(
                            "AUTHZ-001", PILLAR, reflected.getName(),
                            "@ApiResource(resourceKey = \"" + key
                                    + "\") is not registered in the OPA policy bundle or governedResourceKeys.",
                            "Register resource '" + key
                                    + "' in an AuthzResourcePolicyContributor or exclude it explicitly via AuthzGateOptions.excludeResourceKeys."));
                }
            }

            if (noGovernanceSource && inspectedResources == 0 && excludedResources == 0) {
                violations.add(new ConformanceViolation(
                        "AUTHZ-001", PILLAR, basePackage,
                        "requireAllApiResourcesGoverned is enabled, but neither AuthzGateOptions.bundle(...) nor governedResourceKeys(...) was provided.",
                        "Supply AuthzGateOptions.bundle(...) or governedResourceKeys(...), or disable requireAllApiResourcesGoverned(false)."));
            }
        }

        // AUTHZ-003: DomainGovernanceAuthzPolicyMatrix drift guard (AUTHZ-HOST-015)
        if (options.isRuleEnabled("AUTHZ-003")
                && options.requireGovernanceMatrixCheck()
                && options.governanceMatrix() != null) {
            if (!authzAvailable) {
                violations.add(new ConformanceViolation(
                        "AUTHZ-003", PILLAR, basePackage,
                        "governanceMatrix(...) is configured, but praxis-authz-starter is not available on the test classpath to verify AUTHZ-HOST-015 drift.",
                        "Add io.github.codexrodrigues:praxis-authz-starter (<scope>test</scope>) or disable requireGovernanceMatrixCheck(false)."));
            } else if (options.bundle() == null) {
                violations.add(new ConformanceViolation(
                        "AUTHZ-003", PILLAR, basePackage,
                        "governanceMatrix(...) is configured for AUTHZ-HOST-015 drift verification, but AuthzGateOptions.bundle(...) is null.",
                        "Pass the assembled AuthzHostPolicyBootstrapBundle via AuthzGateOptions.bundle(...) or disable requireGovernanceMatrixCheck(false)."));
            } else {
                AuthzClasspathBridge.checkGovernanceMatrixDrift(
                        options.bundle(), options.governanceMatrix(), options, violations);
            }
        }

        return new ConformanceReport(violations);
    }

    private static void checkRawVarMaps(
            String basePackage,
            Path sourceRoot,
            AuthzGateOptions options,
            List<ConformanceViolation> violations
    ) {
        Path packageDir = JavaSourceScanner.packageDirectory(sourceRoot, basePackage);
        for (Path file : JavaSourceScanner.listJavaFiles(packageDir)) {
            String fileName = file.getFileName().toString();
            boolean matchesSuffix = options.policySourceSuffixes().stream().anyMatch(fileName::endsWith);
            if (!matchesSuffix) {
                continue;
            }
            if (isExcludedFileName(fileName, options)) {
                continue;
            }
            String raw = JavaSourceScanner.readUtf8(file);
            String stripped = JavaSourceScanner.stripComments(raw);
            String masked = JavaSourceScanner.stripCommentsAndStringLiterals(raw);
            Matcher matcher = RAW_VAR_MAP_PATTERN.matcher(stripped);
            while (matcher.find()) {
                int start = matcher.start();
                if (start >= masked.length() || masked.charAt(start) == ' ') {
                    continue;
                }
                int line = JavaSourceScanner.lineNumberAt(stripped, start);
                violations.add(new ConformanceViolation(
                        "AUTHZ-002", PILLAR, file + ":" + line,
                        "Raw JSON Logic var map literal '" + matcher.group() + "' is forbidden in policy contributors.",
                        "Replace raw Map.of(\"var\", ...) with typed OpaPolicyExpressions helpers."));
            }
        }
    }

    private static boolean isExcludedClass(Class<?> type, AuthzGateOptions options) {
        return options.excludedClasses().contains(type.getName())
                || options.excludedClasses().contains(type.getSimpleName());
    }

    private static boolean isExcludedFileName(String fileName, AuthzGateOptions options) {
        String simpleName = fileName.endsWith(".java")
                ? fileName.substring(0, fileName.length() - 5)
                : fileName;
        return options.excludedClasses().contains(simpleName);
    }

    private static Class<?> loadClass(JavaClass javaClass) {
        try {
            return Class.forName(
                    javaClass.getName(),
                    false,
                    Thread.currentThread().getContextClassLoader() != null
                            ? Thread.currentThread().getContextClassLoader()
                            : PraxisAuthzConformanceGate.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError ex) {
            return null;
        }
    }
}
