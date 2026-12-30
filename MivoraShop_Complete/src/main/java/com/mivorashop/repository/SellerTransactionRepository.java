package com.mivorashop.repository;

import com.mivorashop.entity.SellerTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SellerTransactionRepository extends JpaRepository<SellerTransaction, Long> {
    List<SellerTransaction> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    List<SellerTransaction> findAllByOrderByCreatedAtDesc();
    boolean existsByOrderItemId(Long orderItemId);
}
