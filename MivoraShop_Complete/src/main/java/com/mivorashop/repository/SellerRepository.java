package com.mivorashop.repository;

import com.mivorashop.entity.Seller;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface SellerRepository extends JpaRepository<Seller, Long> {
    Optional<Seller> findByUserId(Long userId);
    List<Seller> findByApprovalStatusOrderByCreatedAtDesc(String approvalStatus);
    List<Seller> findAllByOrderByCreatedAtDesc();
    long countByApprovalStatus(String approvalStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Seller s WHERE s.id = :id")
    Optional<Seller> findByIdForUpdate(@Param("id") Long id);
}
