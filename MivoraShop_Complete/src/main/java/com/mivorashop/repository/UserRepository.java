package com.mivorashop.repository;

import com.mivorashop.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleOrderByCreatedAtDesc(String role);
    List<User> findByRoleAndStatusOrderByCreatedAtDesc(String role, String status);
    long countByRole(String role);
    long countByRoleAndStatus(String role, String status);
}
