package org.praxisplatform.testkit.fixtures.clean.payroll.internal;

import org.praxisplatform.testkit.fixtures.clean.platform.DomainSampleContributor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(20)
public class PayrollSampleContributor implements DomainSampleContributor {
    @Override
    public String moduleName() {
        return "payroll";
    }
}
