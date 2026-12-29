package org.praxisplatform.testkit.fixtures.broken.arch.beta;

import org.praxisplatform.testkit.fixtures.broken.arch.alpha.internal.AlphaInternalSecret;

public class BetaCrossModuleCaller {
    private final AlphaInternalSecret secret = new AlphaInternalSecret();

    public String leak() {
        return secret.value();
    }
}
