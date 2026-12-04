package com.restoos.erp.purchasing.fixture;

import com.restoos.shared.contract.InventoryContract;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Registers InMemoryInventoryFixtureService in dev/test only when T-06.1 Inventory module is absent.
 */
@Configuration
@Profile({"dev", "test"})
public class PurchasingFallbackConfiguration {

    @Bean
    @ConditionalOnMissingBean(InventoryContract.class)
    public InventoryContract inMemoryInventoryFixtureService() {
        return new InMemoryInventoryFixtureService();
    }
}
