package com.shopledger.repo;

import com.shopledger.domain.ShopOwner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ShopOwnerRepository extends JpaRepository<ShopOwner, Long> {
    Optional<ShopOwner> findByEmail(String email);
}
