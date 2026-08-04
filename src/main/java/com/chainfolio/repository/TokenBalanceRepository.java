package com.chainfolio.repository;

import com.chainfolio.entity.TokenBalance;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenBalanceRepository extends JpaRepository<TokenBalance, UUID> {

    List<TokenBalance> findBySnapshotId(UUID snapshotId);
}
