package org.praxisplatform.testkit.fixtures.broken.arch.contributors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Configuration
@Order(10)
public class ConfigBeanContributor implements BrokenSampleContributor {
    @Override
    public String id() {
        return "config";
    }

    @Bean
    public String unwantedBean() {
        return "nope";
    }
}
