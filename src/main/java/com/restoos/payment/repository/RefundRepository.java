package com.restoos.payment.repository;

import com.restoos.payment.domain.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByPaymentAttemptIdOrderByCreatedAtDesc(Long paymentAttemptId);

    List<Refund> findAllByOrderByCreatedAtDesc();
}

