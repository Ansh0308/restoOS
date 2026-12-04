package com.restoos.payment.repository;

import com.restoos.payment.domain.PaymentAttempt;
import com.restoos.payment.domain.PaymentAttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {

    Optional<PaymentAttempt> findByGatewayOrderId(String gatewayOrderId);

    List<PaymentAttempt> findByBillIdOrderByCreatedAtDesc(Long billId);

    List<PaymentAttempt> findAllByOrderByCreatedAtDesc();

    List<PaymentAttempt> findByStatusOrderByCreatedAtDesc(PaymentAttemptStatus status);
}

