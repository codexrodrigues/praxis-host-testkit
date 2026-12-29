package org.praxisplatform.testkit.fixtures.broken.arch.bootstrap;

import org.praxisplatform.testkit.fixtures.broken.arch.beta.BetaCrossModuleCaller;

public class BadBootstrapRef {
    public BetaCrossModuleCaller caller() {
        return new BetaCrossModuleCaller();
    }
}
