package org.praxisplatform.testkit.authz;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Immutable configuration options for {@link PraxisAuthzConformanceGate}.
 *
 * <p>Accepts optional {@code praxis-authz-starter} objects as {@link Object} so this options class
 * loads safely even when {@code praxis-authz-starter} is absent from a host's test classpath.</p>
 */
public final class AuthzGateOptions {

    private final boolean requireAllApiResourcesGoverned;
    private final boolean forbidRawVarMapsInPolicyContributors;
    private final boolean requireGovernanceMatrixCheck;
    private final boolean failIfAuthzUnavailable;
    private final @Nullable Object bundle;
    private final @Nullable Object governanceMatrix;
    private final Map<String, Class<?>> responseDtoOverrides;
    private final Set<String> governedResourceKeys;
    private final Set<String> excludedResourceKeys;
    private final Set<String> excludedClasses;
    private final Set<String> excludedRuleIds;
    private final Set<String> policySourceSuffixes;

    private AuthzGateOptions(
            boolean requireAllApiResourcesGoverned,
            boolean forbidRawVarMapsInPolicyContributors,
            boolean requireGovernanceMatrixCheck,
            boolean failIfAuthzUnavailable,
            @Nullable Object bundle,
            @Nullable Object governanceMatrix,
            Map<String, Class<?>> responseDtoOverrides,
            Set<String> governedResourceKeys,
            Set<String> excludedResourceKeys,
            Set<String> excludedClasses,
            Set<String> excludedRuleIds,
            Set<String> policySourceSuffixes
    ) {
        this.requireAllApiResourcesGoverned = requireAllApiResourcesGoverned;
        this.forbidRawVarMapsInPolicyContributors = forbidRawVarMapsInPolicyContributors;
        this.requireGovernanceMatrixCheck = requireGovernanceMatrixCheck;
        this.failIfAuthzUnavailable = failIfAuthzUnavailable;
        this.bundle = bundle;
        this.governanceMatrix = governanceMatrix;
        this.responseDtoOverrides = Map.copyOf(responseDtoOverrides);
        this.governedResourceKeys = Set.copyOf(governedResourceKeys);
        this.excludedResourceKeys = Set.copyOf(excludedResourceKeys);
        this.excludedClasses = Set.copyOf(excludedClasses);
        this.excludedRuleIds = Set.copyOf(excludedRuleIds);
        this.policySourceSuffixes = Set.copyOf(policySourceSuffixes);
    }

    /** Returns canonical strict defaults. */
    public static AuthzGateOptions defaults() {
        return new AuthzGateOptions(
                true, true, true, false,
                null, null, Map.of(), Set.of(), Set.of(), Set.of(), Set.of(),
                Set.of("PolicyContributor.java", "PolicySupport.java"));
    }

    public boolean requireAllApiResourcesGoverned() { return requireAllApiResourcesGoverned; }
    public boolean forbidRawVarMapsInPolicyContributors() { return forbidRawVarMapsInPolicyContributors; }
    public boolean requireGovernanceMatrixCheck() { return requireGovernanceMatrixCheck; }
    public boolean failIfAuthzUnavailable() { return failIfAuthzUnavailable; }
    public @Nullable Object bundle() { return bundle; }
    public @Nullable Object governanceMatrix() { return governanceMatrix; }
    public Map<String, Class<?>> responseDtoOverrides() { return responseDtoOverrides; }
    public Set<String> governedResourceKeys() { return governedResourceKeys; }
    public Set<String> excludedResourceKeys() { return excludedResourceKeys; }
    public Set<String> excludedClasses() { return excludedClasses; }
    public Set<String> excludedRuleIds() { return excludedRuleIds; }
    public Set<String> policySourceSuffixes() { return policySourceSuffixes; }

    public AuthzGateOptions requireAllApiResourcesGoverned(boolean value) {
        return copy(value, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, governanceMatrix, responseDtoOverrides,
                governedResourceKeys, excludedResourceKeys, excludedClasses, excludedRuleIds, policySourceSuffixes);
    }

    public AuthzGateOptions forbidRawVarMapsInPolicyContributors(boolean value) {
        return copy(requireAllApiResourcesGoverned, value, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, governanceMatrix, responseDtoOverrides,
                governedResourceKeys, excludedResourceKeys, excludedClasses, excludedRuleIds, policySourceSuffixes);
    }

    public AuthzGateOptions requireGovernanceMatrixCheck(boolean value) {
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, value,
                failIfAuthzUnavailable, bundle, governanceMatrix, responseDtoOverrides,
                governedResourceKeys, excludedResourceKeys, excludedClasses, excludedRuleIds, policySourceSuffixes);
    }

    public AuthzGateOptions failIfAuthzUnavailable(boolean value) {
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                value, bundle, governanceMatrix, responseDtoOverrides,
                governedResourceKeys, excludedResourceKeys, excludedClasses, excludedRuleIds, policySourceSuffixes);
    }

    /** Supplies an {@code AuthzHostPolicyBootstrapBundle} instance for coverage and drift checks. */
    public AuthzGateOptions bundle(@Nullable Object bundle) {
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, governanceMatrix, responseDtoOverrides,
                governedResourceKeys, excludedResourceKeys, excludedClasses, excludedRuleIds, policySourceSuffixes);
    }

    /** Supplies a {@code DomainGovernanceAuthzPolicyMatrix} instance for {@code AUTHZ-HOST-015} checks. */
    public AuthzGateOptions governanceMatrix(@Nullable Object matrix) {
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, matrix, responseDtoOverrides,
                governedResourceKeys, excludedResourceKeys, excludedClasses, excludedRuleIds, policySourceSuffixes);
    }

    public AuthzGateOptions responseDtoOverrides(Map<String, Class<?>> overrides) {
        Objects.requireNonNull(overrides, "overrides is required");
        Map<String, Class<?>> merged = new LinkedHashMap<>(responseDtoOverrides);
        merged.putAll(overrides);
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, governanceMatrix, merged,
                governedResourceKeys, excludedResourceKeys, excludedClasses, excludedRuleIds, policySourceSuffixes);
    }

    public AuthzGateOptions governedResourceKeys(Collection<String> keys) {
        Objects.requireNonNull(keys, "keys is required");
        Set<String> merged = new LinkedHashSet<>(governedResourceKeys);
        keys.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, governanceMatrix, responseDtoOverrides,
                merged, excludedResourceKeys, excludedClasses, excludedRuleIds, policySourceSuffixes);
    }

    public AuthzGateOptions excludeResourceKeys(Collection<String> keys) {
        Objects.requireNonNull(keys, "keys is required");
        Set<String> merged = new LinkedHashSet<>(excludedResourceKeys);
        keys.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, governanceMatrix, responseDtoOverrides,
                governedResourceKeys, merged, excludedClasses, excludedRuleIds, policySourceSuffixes);
    }

    public AuthzGateOptions excludeClasses(Collection<String> classNames) {
        Objects.requireNonNull(classNames, "classNames is required");
        Set<String> merged = new LinkedHashSet<>(excludedClasses);
        classNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, governanceMatrix, responseDtoOverrides,
                governedResourceKeys, excludedResourceKeys, merged, excludedRuleIds, policySourceSuffixes);
    }

    public AuthzGateOptions excludeRuleIds(Collection<String> ruleIds) {
        Objects.requireNonNull(ruleIds, "ruleIds is required");
        Set<String> merged = new LinkedHashSet<>(excludedRuleIds);
        ruleIds.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, governanceMatrix, responseDtoOverrides,
                governedResourceKeys, excludedResourceKeys, excludedClasses, merged, policySourceSuffixes);
    }

    public AuthzGateOptions additionalPolicySourceSuffixes(Collection<String> suffixes) {
        Objects.requireNonNull(suffixes, "suffixes is required");
        Set<String> merged = new LinkedHashSet<>(policySourceSuffixes);
        suffixes.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(requireAllApiResourcesGoverned, forbidRawVarMapsInPolicyContributors, requireGovernanceMatrixCheck,
                failIfAuthzUnavailable, bundle, governanceMatrix, responseDtoOverrides,
                governedResourceKeys, excludedResourceKeys, excludedClasses, excludedRuleIds, merged);
    }

    boolean isRuleEnabled(String ruleId) {
        return !excludedRuleIds.contains(ruleId);
    }

    private static AuthzGateOptions copy(
            boolean requireAllApiResourcesGoverned,
            boolean forbidRawVarMapsInPolicyContributors,
            boolean requireGovernanceMatrixCheck,
            boolean failIfAuthzUnavailable,
            @Nullable Object bundle,
            @Nullable Object governanceMatrix,
            Map<String, Class<?>> responseDtoOverrides,
            Set<String> governedResourceKeys,
            Set<String> excludedResourceKeys,
            Set<String> excludedClasses,
            Set<String> excludedRuleIds,
            Set<String> policySourceSuffixes
    ) {
        return new AuthzGateOptions(
                requireAllApiResourcesGoverned,
                forbidRawVarMapsInPolicyContributors,
                requireGovernanceMatrixCheck,
                failIfAuthzUnavailable,
                bundle,
                governanceMatrix,
                responseDtoOverrides,
                governedResourceKeys,
                excludedResourceKeys,
                excludedClasses,
                excludedRuleIds,
                policySourceSuffixes
        );
    }
}
