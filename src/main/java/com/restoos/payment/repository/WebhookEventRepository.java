package com.restoos.payment.repository;

import com.restoos.payment.domain.WebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, Long> {

    Optional<WebhookEvent> findByProviderAndProviderEventId(String provider, String providerEventId);
}

