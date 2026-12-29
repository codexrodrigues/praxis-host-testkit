package org.praxisplatform.testkit.fixtures.broken.arch.contributors;

import org.springframework.core.annotation.Order;

@Order(10)
public class MissingComponentContributor implements BrokenSampleContributor {
    @Override
    public String id() {
        return "missing";
    }
}
