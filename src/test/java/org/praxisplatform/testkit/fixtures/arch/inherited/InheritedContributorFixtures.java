package org.praxisplatform.testkit.fixtures.arch.inherited;

import org.praxisplatform.testkit.fixtures.arch.base.ExternalBaseSpiContributor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

public final class InheritedContributorFixtures {

    private InheritedContributorFixtures() {
    }

    public interface InheritedRuleSpi {
    }

    public abstract static class BaseRuleContributor implements InheritedRuleSpi {
    }

    public static class ChildMissingComponentContributor extends BaseRuleContributor {
    }

    @Component
    @Order(55)
    public static class ChildValidContributor extends BaseRuleContributor {
    }

    @Component
    @Order(55)
    public static class SiblingDuplicateOrderContributor implements InheritedRuleSpi {
    }

    public static class ChildExternalBaseContributor extends ExternalBaseSpiContributor {
    }
}
