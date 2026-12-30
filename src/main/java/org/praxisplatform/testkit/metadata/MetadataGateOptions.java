package org.praxisplatform.testkit.metadata;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable configuration options for {@link PraxisMetadataConformanceGate}.
 *
 * <p>Supports incremental brownfield adoption via {@link #excludeResourceKeys(Collection)},
 * {@link #excludeClasses(Collection)}, and {@link #excludeRuleIds(Collection)}.</p>
 */
public final class MetadataGateOptions {

    /** Default maximum concise editorial label length (aligned with Praxis editorial rules). */
    public static final int DEFAULT_MAX_LABEL_LENGTH = 36;

    private final boolean requireResourceIdentityOnAllResources;
    private final boolean requireResourceIdentityParity;
    private final boolean requireControllerAndDtoIdentityParity;
    private final int maxLabelLength;
    private final boolean validateExpressions;
    private final Set<String> excludedResourceKeys;
    private final Set<String> excludedClasses;
    private final Set<String> excludedRuleIds;

    private MetadataGateOptions(
            boolean requireResourceIdentityOnAllResources,
            boolean requireResourceIdentityParity,
            boolean requireControllerAndDtoIdentityParity,
            int maxLabelLength,
            boolean validateExpressions,
            Set<String> excludedResourceKeys,
            Set<String> excludedClasses,
            Set<String> excludedRuleIds
    ) {
        if (maxLabelLength < 1) {
            throw new IllegalArgumentException("maxLabelLength must be >= 1");
        }
        this.requireResourceIdentityOnAllResources = requireResourceIdentityOnAllResources;
        this.requireResourceIdentityParity = requireResourceIdentityParity;
        this.requireControllerAndDtoIdentityParity = requireControllerAndDtoIdentityParity;
        this.maxLabelLength = maxLabelLength;
        this.validateExpressions = validateExpressions;
        this.excludedResourceKeys = Set.copyOf(excludedResourceKeys);
        this.excludedClasses = Set.copyOf(excludedClasses);
        this.excludedRuleIds = Set.copyOf(excludedRuleIds);
    }

    /** Returns canonical strict defaults. */
    public static MetadataGateOptions defaults() {
        return new MetadataGateOptions(
                false, true, false, DEFAULT_MAX_LABEL_LENGTH, true, Set.of(), Set.of(), Set.of());
    }

    public boolean requireResourceIdentityOnAllResources() { return requireResourceIdentityOnAllResources; }
    public boolean requireResourceIdentityParity() { return requireResourceIdentityParity; }
    public boolean requireControllerAndDtoIdentityParity() { return requireControllerAndDtoIdentityParity; }
    public int maxLabelLength() { return maxLabelLength; }
    public boolean validateExpressions() { return validateExpressions; }
    public Set<String> excludedResourceKeys() { return excludedResourceKeys; }
    public Set<String> excludedClasses() { return excludedClasses; }
    public Set<String> excludedRuleIds() { return excludedRuleIds; }

    public MetadataGateOptions requireResourceIdentityOnAllResources(boolean value) {
        return new MetadataGateOptions(value, requireResourceIdentityParity,
                requireControllerAndDtoIdentityParity, maxLabelLength,
                validateExpressions, excludedResourceKeys, excludedClasses, excludedRuleIds);
    }

    public MetadataGateOptions requireResourceIdentityParity(boolean value) {
        return new MetadataGateOptions(requireResourceIdentityOnAllResources, value,
                requireControllerAndDtoIdentityParity, maxLabelLength,
                validateExpressions, excludedResourceKeys, excludedClasses, excludedRuleIds);
    }

    public MetadataGateOptions requireControllerAndDtoIdentityParity(boolean value) {
        return new MetadataGateOptions(requireResourceIdentityOnAllResources, requireResourceIdentityParity,
                value, maxLabelLength, validateExpressions, excludedResourceKeys, excludedClasses, excludedRuleIds);
    }

    public MetadataGateOptions maxLabelLength(int value) {
        return new MetadataGateOptions(requireResourceIdentityOnAllResources, requireResourceIdentityParity,
                requireControllerAndDtoIdentityParity, value,
                validateExpressions, excludedResourceKeys, excludedClasses, excludedRuleIds);
    }

    public MetadataGateOptions validateExpressions(boolean value) {
        return new MetadataGateOptions(requireResourceIdentityOnAllResources, requireResourceIdentityParity,
                requireControllerAndDtoIdentityParity, maxLabelLength, value,
                excludedResourceKeys, excludedClasses, excludedRuleIds);
    }

    public MetadataGateOptions excludeResourceKeys(Collection<String> keys) {
        Objects.requireNonNull(keys, "keys is required");
        Set<String> merged = new LinkedHashSet<>(excludedResourceKeys);
        keys.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return new MetadataGateOptions(requireResourceIdentityOnAllResources, requireResourceIdentityParity,
                requireControllerAndDtoIdentityParity, maxLabelLength, validateExpressions,
                merged, excludedClasses, excludedRuleIds);
    }

    public MetadataGateOptions excludeClasses(Collection<String> classNames) {
        Objects.requireNonNull(classNames, "classNames is required");
        Set<String> merged = new LinkedHashSet<>(excludedClasses);
        classNames.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return new MetadataGateOptions(requireResourceIdentityOnAllResources, requireResourceIdentityParity,
                requireControllerAndDtoIdentityParity, maxLabelLength, validateExpressions,
                excludedResourceKeys, merged, excludedRuleIds);
    }

    public MetadataGateOptions excludeRuleIds(Collection<String> ruleIds) {
        Objects.requireNonNull(ruleIds, "ruleIds is required");
        Set<String> merged = new LinkedHashSet<>(excludedRuleIds);
        ruleIds.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return new MetadataGateOptions(requireResourceIdentityOnAllResources, requireResourceIdentityParity,
                requireControllerAndDtoIdentityParity, maxLabelLength, validateExpressions,
                excludedResourceKeys, excludedClasses, merged);
    }

    boolean isRuleEnabled(String ruleId) {
        return !excludedRuleIds.contains(ruleId);
    }

    boolean isClassExcluded(Class<?> type) {
        return excludedClasses.contains(type.getName()) || excludedClasses.contains(type.getSimpleName());
    }
}
