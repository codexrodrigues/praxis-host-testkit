package org.praxisplatform.testkit.architecture;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable configuration options for {@link PraxisModularSpiConformanceGate}.
 *
 * <p>Allows incremental brownfield adoption via allowlists ({@link #excludeClasses(Collection)},
 * {@link #excludePackages(Collection)}, {@link #excludeRuleIds(Collection)}) and opt-in flags.</p>
 */
public final class ModularSpiGateOptions {

    private final String platformPackage;
    private final String bootstrapPackage;
    private final boolean enforceInternalIsolation;
    private final boolean enforcePlatformAndBootstrapIsolation;
    private final boolean enforceContributorConventions;
    private final boolean requireUniqueContributorOrder;
    private final boolean requireNullMarkedPackages;
    private final boolean forbidNullAwaySuppressions;
    private final boolean forbidWildcardImports;
    private final String contributorSuffix;
    private final Set<Class<?>> contributorInterfaces;
    private final boolean matchContributorsBySuffixOnly;
    private final Set<String> excludedClasses;
    private final Set<String> excludedPackages;
    private final Set<String> excludedRuleIds;

    private ModularSpiGateOptions(
            String platformPackage,
            String bootstrapPackage,
            boolean enforceInternalIsolation,
            boolean enforcePlatformAndBootstrapIsolation,
            boolean enforceContributorConventions,
            boolean requireUniqueContributorOrder,
            boolean requireNullMarkedPackages,
            boolean forbidNullAwaySuppressions,
            boolean forbidWildcardImports,
            String contributorSuffix,
            Set<Class<?>> contributorInterfaces,
            boolean matchContributorsBySuffixOnly,
            Set<String> excludedClasses,
            Set<String> excludedPackages,
            Set<String> excludedRuleIds
    ) {
        this.platformPackage = normalizeSegment(platformPackage, "platform");
        this.bootstrapPackage = normalizeSegment(bootstrapPackage, "bootstrap");
        this.enforceInternalIsolation = enforceInternalIsolation;
        this.enforcePlatformAndBootstrapIsolation = enforcePlatformAndBootstrapIsolation;
        this.enforceContributorConventions = enforceContributorConventions;
        this.requireUniqueContributorOrder = requireUniqueContributorOrder;
        this.requireNullMarkedPackages = requireNullMarkedPackages;
        this.forbidNullAwaySuppressions = forbidNullAwaySuppressions;
        this.forbidWildcardImports = forbidWildcardImports;
        this.contributorSuffix = (contributorSuffix == null || contributorSuffix.isBlank())
                ? "Contributor"
                : contributorSuffix.trim();
        this.contributorInterfaces = Set.copyOf(contributorInterfaces);
        this.matchContributorsBySuffixOnly = matchContributorsBySuffixOnly;
        this.excludedClasses = Set.copyOf(excludedClasses);
        this.excludedPackages = Set.copyOf(excludedPackages);
        this.excludedRuleIds = Set.copyOf(excludedRuleIds);
    }

    /** Returns canonical modular defaults (internal, platform/bootstrap, and contributor rules enabled). */
    public static ModularSpiGateOptions defaults() {
        return new ModularSpiGateOptions(
                "platform", "bootstrap",
                true, true, true, true,
                false, false, false,
                "Contributor", Set.of(), false, Set.of(), Set.of(), Set.of());
    }

    public String platformPackage() { return platformPackage; }
    public String bootstrapPackage() { return bootstrapPackage; }
    public boolean enforceInternalIsolation() { return enforceInternalIsolation; }
    public boolean enforcePlatformAndBootstrapIsolation() { return enforcePlatformAndBootstrapIsolation; }
    public boolean enforceContributorConventions() { return enforceContributorConventions; }
    public boolean requireUniqueContributorOrder() { return requireUniqueContributorOrder; }
    public boolean requireNullMarkedPackages() { return requireNullMarkedPackages; }
    public boolean forbidNullAwaySuppressions() { return forbidNullAwaySuppressions; }
    public boolean forbidWildcardImports() { return forbidWildcardImports; }
    public String contributorSuffix() { return contributorSuffix; }
    public Set<Class<?>> contributorInterfaces() { return contributorInterfaces; }
    public boolean matchContributorsBySuffixOnly() { return matchContributorsBySuffixOnly; }
    public Set<String> excludedClasses() { return excludedClasses; }
    public Set<String> excludedPackages() { return excludedPackages; }
    public Set<String> excludedRuleIds() { return excludedRuleIds; }

    public ModularSpiGateOptions platformPackage(String value) {
        return copy(value, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions bootstrapPackage(String value) {
        return copy(platformPackage, value, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions enforceInternalIsolation(boolean value) {
        return copy(platformPackage, bootstrapPackage, value, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions enforcePlatformAndBootstrapIsolation(boolean value) {
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, value,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions enforceContributorConventions(boolean value) {
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                value, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions requireUniqueContributorOrder(boolean value) {
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, value, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions requireNullMarkedPackages(boolean value) {
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, value,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions forbidNullAwaySuppressions(boolean value) {
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                value, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions forbidWildcardImports(boolean value) {
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, value, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions contributorSuffix(String suffix) {
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, suffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions contributorInterfaces(Collection<Class<?>> interfaces) {
        Objects.requireNonNull(interfaces, "interfaces is required");
        Set<Class<?>> merged = new LinkedHashSet<>(contributorInterfaces);
        merged.addAll(interfaces);
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, merged,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions matchContributorsBySuffixOnly(boolean value) {
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                value, excludedClasses, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions excludeClasses(Collection<String> classNames) {
        Objects.requireNonNull(classNames, "classNames is required");
        Set<String> merged = new LinkedHashSet<>(excludedClasses);
        classNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, merged, excludedPackages, excludedRuleIds);
    }

    public ModularSpiGateOptions excludePackages(Collection<String> packagePrefixes) {
        Objects.requireNonNull(packagePrefixes, "packagePrefixes is required");
        Set<String> merged = new LinkedHashSet<>(excludedPackages);
        packagePrefixes.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, merged, excludedRuleIds);
    }

    public ModularSpiGateOptions excludeRuleIds(Collection<String> ruleIds) {
        Objects.requireNonNull(ruleIds, "ruleIds is required");
        Set<String> merged = new LinkedHashSet<>(excludedRuleIds);
        ruleIds.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(platformPackage, bootstrapPackage, enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder, requireNullMarkedPackages,
                forbidNullAwaySuppressions, forbidWildcardImports, contributorSuffix, contributorInterfaces,
                matchContributorsBySuffixOnly, excludedClasses, excludedPackages, merged);
    }

    boolean isRuleEnabled(String ruleId) {
        return !excludedRuleIds.contains(ruleId);
    }

    boolean isClassExcluded(String fqn, String simpleName, String pkg) {
        if (excludedClasses.contains(fqn) || excludedClasses.contains(simpleName)) {
            return true;
        }
        return isPackageExcluded(pkg);
    }

    boolean isPackageExcluded(String pkg) {
        for (String prefix : excludedPackages) {
            if (pkg.equals(prefix) || pkg.startsWith(prefix + ".")) {
                return true;
            }
        }
        return false;
    }

    private static String normalizeSegment(String raw, String fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return raw.trim();
    }

    private static ModularSpiGateOptions copy(
            String platformPackage,
            String bootstrapPackage,
            boolean enforceInternalIsolation,
            boolean enforcePlatformAndBootstrapIsolation,
            boolean enforceContributorConventions,
            boolean requireUniqueContributorOrder,
            boolean requireNullMarkedPackages,
            boolean forbidNullAwaySuppressions,
            boolean forbidWildcardImports,
            String contributorSuffix,
            Set<Class<?>> contributorInterfaces,
            boolean matchContributorsBySuffixOnly,
            Set<String> excludedClasses,
            Set<String> excludedPackages,
            Set<String> excludedRuleIds
    ) {
        return new ModularSpiGateOptions(
                platformPackage, bootstrapPackage,
                enforceInternalIsolation, enforcePlatformAndBootstrapIsolation,
                enforceContributorConventions, requireUniqueContributorOrder,
                requireNullMarkedPackages, forbidNullAwaySuppressions, forbidWildcardImports,
                contributorSuffix, contributorInterfaces, matchContributorsBySuffixOnly,
                excludedClasses, excludedPackages, excludedRuleIds);
    }
}
