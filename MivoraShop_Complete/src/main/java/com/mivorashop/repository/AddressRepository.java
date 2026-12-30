package com.mivorashop.repository;

import com.mivorashop.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByCustomerIdOrderByIsDefaultDescCreatedAtDesc(Long customerId);
}
