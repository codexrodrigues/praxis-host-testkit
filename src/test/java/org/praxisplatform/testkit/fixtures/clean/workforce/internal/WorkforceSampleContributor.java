package org.praxisplatform.testkit.fixtures.clean.workforce.internal;

import org.praxisplatform.testkit.fixtures.clean.platform.DomainSampleContributor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class WorkforceSampleContributor implements DomainSampleContributor {
    @Override
    public String moduleName() {
        return "workforce";
    }
}
