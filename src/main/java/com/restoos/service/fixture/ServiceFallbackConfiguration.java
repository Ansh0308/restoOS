package com.restoos.service.fixture;

import com.restoos.shared.contract.OrderContract;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Registers SyntheticOrderFixtureSource only in dev/test when Ansh's ordering module (T-03.1) is absent.
 * Never active in production configuration.
 */
@Configuration
@Profile({"dev", "test"})
public class ServiceFallbackConfiguration {

    @Bean
    @ConditionalOnMissingBean(OrderContract.class)
    public OrderContract syntheticOrderFixtureSource() {
        return new SyntheticOrderFixtureSource();
    }
}
