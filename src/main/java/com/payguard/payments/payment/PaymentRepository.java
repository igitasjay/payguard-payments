package com.payguard.payments.payment;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByOrderId(Long orderId, Sort sort);

    long countByOrderId(Long orderId);

    long countByOrderIdAndStatus(Long orderId, PaymentStatus status);
}
