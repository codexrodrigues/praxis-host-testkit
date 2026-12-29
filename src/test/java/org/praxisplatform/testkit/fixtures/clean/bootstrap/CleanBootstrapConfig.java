package org.praxisplatform.testkit.fixtures.clean.bootstrap;

import java.util.List;
import org.praxisplatform.testkit.fixtures.clean.platform.DomainSampleContributor;

public class CleanBootstrapConfig {
    public List<String> moduleNames(List<DomainSampleContributor> contributors) {
        return contributors.stream().map(DomainSampleContributor::moduleName).toList();
    }
}
