package org.praxisplatform.testkit.fixtures.clean.payroll.internal;

import java.math.BigDecimal;

public class PayrollAmountContributor {

    public BigDecimal applyBonus(BigDecimal baseAmount, BigDecimal bonus) {
        return baseAmount.add(bonus);
    }
}
