package org.praxisplatform.testkit.fixtures.arch.helpers;

import java.io.Serializable;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

public final class HelperContributorFixtures {

    private HelperContributorFixtures() {
    }

    public interface SpiAlpha {
    }

    public interface SpiBeta {
    }

    public interface UnrelatedSpi {
    }

    public static class PlainHelperContributor {
    }

    public static class ComparableOnlyHelperContributor implements Comparable<ComparableOnlyHelperContributor> {
        @Override
        public int compareTo(ComparableOnlyHelperContributor other) {
            return 0;
        }
    }

    public static class MarkerOnlyHelperContributor
            implements Serializable, Comparable<MarkerOnlyHelperContributor>, Ordered, InitializingBean, ApplicationContextAware {
        @Override
        public int compareTo(MarkerOnlyHelperContributor other) {
            return 0;
        }

        @Override
        public int getOrder() {
            return 0;
        }

        @Override
        public void afterPropertiesSet() {
        }

        @Override
        public void setApplicationContext(ApplicationContext applicationContext) {
        }
    }

    @Component
    @Order(10)
    public static class FirstSpiContributor implements Serializable, Ordered, SpiAlpha {
        @Override
        public int getOrder() {
            return 10;
        }
    }

    @Component
    @Order(10)
    public static class SecondSpiContributor implements Serializable, Ordered, SpiBeta {
        @Override
        public int getOrder() {
            return 10;
        }
    }

    public static class MissingComponentRealSpiContributor implements UnrelatedSpi {
    }
}
