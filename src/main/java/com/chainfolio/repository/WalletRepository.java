package com.chainfolio.repository;

import com.chainfolio.entity.Wallet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    Optional<Wallet> findByAddress(String address);

    List<Wallet> findTop20ByOrderByCreatedAtDesc();
}
