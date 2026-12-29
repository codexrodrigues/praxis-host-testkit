package org.praxisplatform.testkit.rules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable configuration options for {@link PraxisRulesConformanceGate}.
 *
 * <p>Accepts optional {@code praxis-rules-engine} contributor instances as {@link Object} so this
 * options class loads safely even when {@code praxis-rules-engine} is absent from a host's test
 * classpath.</p>
 */
public final class RulesGateOptions {

    private final List<Object> contributors;
    private final boolean requireAtLeastOneContributor;
    private final boolean requireDidacticMetadata;
    private final boolean requireNonEmptyDidacticScenarios;
    private final boolean failIfRulesEngineUnavailable;
    private final Set<String> excludedRuleSetKeys;
    private final Set<String> excludedRuleIds;

    private RulesGateOptions(
            List<Object> contributors,
            boolean requireAtLeastOneContributor,
            boolean requireDidacticMetadata,
            boolean requireNonEmptyDidacticScenarios,
            boolean failIfRulesEngineUnavailable,
            Set<String> excludedRuleSetKeys,
            Set<String> excludedRuleIds
    ) {
        this.contributors = List.copyOf(contributors);
        this.requireAtLeastOneContributor = requireAtLeastOneContributor;
        this.requireDidacticMetadata = requireDidacticMetadata;
        this.requireNonEmptyDidacticScenarios = requireNonEmptyDidacticScenarios;
        this.failIfRulesEngineUnavailable = failIfRulesEngineUnavailable;
        this.excludedRuleSetKeys = Set.copyOf(excludedRuleSetKeys);
        this.excludedRuleIds = Set.copyOf(excludedRuleIds);
    }

    /** Returns canonical strict defaults. */
    public static RulesGateOptions defaults() {
        return new RulesGateOptions(List.of(), true, false, false, false, Set.of(), Set.of());
    }

    public List<Object> contributors() { return contributors; }
    public boolean requireAtLeastOneContributor() { return requireAtLeastOneContributor; }
    public boolean requireDidacticMetadata() { return requireDidacticMetadata; }
    public boolean requireNonEmptyDidacticScenarios() { return requireNonEmptyDidacticScenarios; }
    public boolean failIfRulesEngineUnavailable() { return failIfRulesEngineUnavailable; }
    public Set<String> excludedRuleSetKeys() { return excludedRuleSetKeys; }
    public Set<String> excludedRuleIds() { return excludedRuleIds; }

    /** Adds a single {@code RuleSetBundleContributor} instance to validate. */
    public RulesGateOptions contributor(Object contributor) {
        Objects.requireNonNull(contributor, "contributor is required");
        List<Object> merged = new ArrayList<>(contributors);
        merged.add(contributor);
        return copy(merged, requireAtLeastOneContributor, requireDidacticMetadata,
                requireNonEmptyDidacticScenarios, failIfRulesEngineUnavailable,
                excludedRuleSetKeys, excludedRuleIds);
    }

    /** Adds multiple {@code RuleSetBundleContributor} instances to validate. */
    public RulesGateOptions contributors(Collection<?> newContributors) {
        Objects.requireNonNull(newContributors, "newContributors is required");
        List<Object> merged = new ArrayList<>(contributors);
        for (Object item : newContributors) {
            merged.add(Objects.requireNonNull(item, "contributor must not be null"));
        }
        return copy(merged, requireAtLeastOneContributor, requireDidacticMetadata,
                requireNonEmptyDidacticScenarios, failIfRulesEngineUnavailable,
                excludedRuleSetKeys, excludedRuleIds);
    }

    public RulesGateOptions requireAtLeastOneContributor(boolean value) {
        return copy(contributors, value, requireDidacticMetadata,
                requireNonEmptyDidacticScenarios, failIfRulesEngineUnavailable,
                excludedRuleSetKeys, excludedRuleIds);
    }

    public RulesGateOptions requireDidacticMetadata(boolean value) {
        return copy(contributors, requireAtLeastOneContributor, value,
                requireNonEmptyDidacticScenarios, failIfRulesEngineUnavailable,
                excludedRuleSetKeys, excludedRuleIds);
    }

    public RulesGateOptions requireNonEmptyDidacticScenarios(boolean value) {
        return copy(contributors, requireAtLeastOneContributor, requireDidacticMetadata,
                value, failIfRulesEngineUnavailable, excludedRuleSetKeys, excludedRuleIds);
    }

    public RulesGateOptions failIfRulesEngineUnavailable(boolean value) {
        return copy(contributors, requireAtLeastOneContributor, requireDidacticMetadata,
                requireNonEmptyDidacticScenarios, value, excludedRuleSetKeys, excludedRuleIds);
    }

    public RulesGateOptions excludeRuleSetKeys(Collection<String> keys) {
        Objects.requireNonNull(keys, "keys is required");
        Set<String> merged = new LinkedHashSet<>(excludedRuleSetKeys);
        keys.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(contributors, requireAtLeastOneContributor, requireDidacticMetadata,
                requireNonEmptyDidacticScenarios, failIfRulesEngineUnavailable,
                merged, excludedRuleIds);
    }

    public RulesGateOptions excludeRuleIds(Collection<String> ruleIds) {
        Objects.requireNonNull(ruleIds, "ruleIds is required");
        Set<String> merged = new LinkedHashSet<>(excludedRuleIds);
        ruleIds.stream().filter(Objects::nonNull).map(String::trim).filter(s -> !s.isEmpty()).forEach(merged::add);
        return copy(contributors, requireAtLeastOneContributor, requireDidacticMetadata,
                requireNonEmptyDidacticScenarios, failIfRulesEngineUnavailable,
                excludedRuleSetKeys, merged);
    }

    boolean isRuleEnabled(String ruleId) {
        return !excludedRuleIds.contains(ruleId);
    }

    private static RulesGateOptions copy(
            List<Object> contributors,
            boolean requireAtLeastOneContributor,
            boolean requireDidacticMetadata,
            boolean requireNonEmptyDidacticScenarios,
            boolean failIfRulesEngineUnavailable,
            Set<String> excludedRuleSetKeys,
            Set<String> excludedRuleIds
    ) {
        return new RulesGateOptions(
                contributors,
                requireAtLeastOneContributor,
                requireDidacticMetadata,
                requireNonEmptyDidacticScenarios,
                failIfRulesEngineUnavailable,
                excludedRuleSetKeys,
                excludedRuleIds);
    }
}
