package com.chainfolio.repository;

import com.chainfolio.entity.PortfolioSnapshot;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioSnapshotRepository extends JpaRepository<PortfolioSnapshot, UUID> {

    List<PortfolioSnapshot> findByWalletIdOrderByCreatedAtDesc(UUID walletId);
}
