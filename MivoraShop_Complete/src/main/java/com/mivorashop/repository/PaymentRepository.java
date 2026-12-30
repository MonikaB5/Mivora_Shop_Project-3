package com.mivorashop.repository;

import com.mivorashop.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByOrderIdOrderByCreatedAtDesc(Long orderId);
    Optional<Payment> findTopByOrderIdOrderByCreatedAtDesc(Long orderId);
    List<Payment> findAllByOrderByCreatedAtDesc();
}
