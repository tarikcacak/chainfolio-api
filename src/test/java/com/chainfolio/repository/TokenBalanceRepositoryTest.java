package com.chainfolio.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.chainfolio.TestcontainersConfiguration;
import com.chainfolio.entity.PortfolioSnapshot;
import com.chainfolio.entity.TokenBalance;
import com.chainfolio.entity.Wallet;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class TokenBalanceRepositoryTest {

    @Autowired private WalletRepository walletRepository;
    @Autowired private PortfolioSnapshotRepository portfolioSnapshotRepository;
    @Autowired private TokenBalanceRepository tokenBalanceRepository;
    @Autowired private EntityManager entityManager;

    @Test
    void findBySnapshotIdReturnsOnlyTokensForThatSnapshot() {
        Wallet wallet = walletRepository.saveAndFlush(Wallet.builder().address("0x" + "e".repeat(40)).build());
        PortfolioSnapshot snapshotA =
                portfolioSnapshotRepository.saveAndFlush(
                        PortfolioSnapshot.builder().wallet(wallet).ethBalance(BigDecimal.ONE).build());
        PortfolioSnapshot snapshotB =
                portfolioSnapshotRepository.saveAndFlush(
                        PortfolioSnapshot.builder().wallet(wallet).ethBalance(BigDecimal.TEN).build());

        tokenBalanceRepository.saveAndFlush(
                TokenBalance.builder()
                        .snapshot(snapshotA)
                        .symbol("USDC")
                        .contract("0xc1")
                        .balance(BigDecimal.ONE)
                        .build());
        tokenBalanceRepository.saveAndFlush(
                TokenBalance.builder()
                        .snapshot(snapshotB)
                        .symbol("WETH")
                        .contract("0xc2")
                        .balance(BigDecimal.TEN)
                        .build());

        List<TokenBalance> resultA = tokenBalanceRepository.findBySnapshotId(snapshotA.getId());

        assertThat(resultA).hasSize(1);
        assertThat(resultA.get(0).getSymbol()).isEqualTo("USDC");
    }

    @Test
    void findBySnapshotIdReturnsEmptyForUnknownSnapshot() {
        assertThat(tokenBalanceRepository.findBySnapshotId(UUID.randomUUID())).isEmpty();
    }

    @Test
    void cascadeDeletesTokenBalancesWhenSnapshotDeleted() {
        Wallet wallet = walletRepository.saveAndFlush(Wallet.builder().address("0x" + "f".repeat(40)).build());
        PortfolioSnapshot snapshot =
                portfolioSnapshotRepository.saveAndFlush(
                        PortfolioSnapshot.builder().wallet(wallet).ethBalance(BigDecimal.ONE).build());
        tokenBalanceRepository.saveAndFlush(
                TokenBalance.builder()
                        .snapshot(snapshot)
                        .symbol("USDC")
                        .contract("0xc1")
                        .balance(BigDecimal.ONE)
                        .build());

        UUID snapshotId = snapshot.getId();
        // Detach everything first: Postgres's ON DELETE CASCADE handles the child row, but Hibernate
        // doesn't know that — deleting the parent while a managed TokenBalance still references it
        // in the same persistence context confuses flush-time association checks.
        entityManager.clear();

        portfolioSnapshotRepository.deleteById(snapshotId);
        portfolioSnapshotRepository.flush();

        assertThat(tokenBalanceRepository.findBySnapshotId(snapshotId)).isEmpty();
    }
}
