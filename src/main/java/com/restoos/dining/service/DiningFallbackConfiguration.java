package com.restoos.dining.service;

import com.restoos.shared.contract.MenuReadContract;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers parallel-development fallbacks only when Bhavin's menu/tablemanagement beans are absent.
 */
@Configuration
public class DiningFallbackConfiguration {

    @Bean
    @ConditionalOnMissingBean(TableQrLookupContract.class)
    public TableQrLookupContract defaultTableQrLookupAdapter() {
        return new DefaultTableQrLookupAdapter();
    }

    @Bean
    @ConditionalOnMissingBean(MenuReadContract.class)
    public MenuReadContract fakeMenuReadService() {
        return new FakeMenuReadService();
    }
}

