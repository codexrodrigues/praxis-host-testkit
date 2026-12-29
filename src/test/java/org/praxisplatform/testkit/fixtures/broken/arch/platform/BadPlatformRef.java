package org.praxisplatform.testkit.fixtures.broken.arch.platform;

import org.praxisplatform.testkit.fixtures.broken.arch.beta.BetaCrossModuleCaller;

public class BadPlatformRef {
    public BetaCrossModuleCaller caller() {
        return new BetaCrossModuleCaller();
    }
}
