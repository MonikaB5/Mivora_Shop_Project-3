package com.mivorashop.repository;

import com.mivorashop.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByStatusOrderByCreatedAtDesc(String status);
    List<Product> findBySellerIdAndStatusNotOrderByCreatedAtDesc(Long sellerId, String excludedStatus);
    List<Product> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    List<Product> findByCategoryIdAndStatusOrderByCreatedAtDesc(Long categoryId, String status);
    List<Product> findByStatusNotOrderByCreatedAtDesc(String excludedStatus);
    long countByStatus(String status);
    long countBySellerIdAndStatusNot(Long sellerId, String excludedStatus);
    long countBySellerIdAndStatus(Long sellerId, String status);
    boolean existsBySku(String sku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT p FROM Product p
        WHERE p.status = 'ACTIVE'
          AND (:categoryId IS NULL OR p.category.id = :categoryId)
          AND (:minPrice IS NULL OR p.price >= :minPrice)
          AND (:maxPrice IS NULL OR p.price <= :maxPrice)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(COALESCE(p.brand, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(p.category.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    List<Product> searchActive(
            @Param("keyword") String keyword,
            @Param("categoryId") Long categoryId,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice);
}
