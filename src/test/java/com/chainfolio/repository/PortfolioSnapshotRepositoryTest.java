package com.chainfolio.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.chainfolio.TestcontainersConfiguration;
import com.chainfolio.entity.PortfolioSnapshot;
import com.chainfolio.entity.Wallet;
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
class PortfolioSnapshotRepositoryTest {

    @Autowired private WalletRepository walletRepository;
    @Autowired private PortfolioSnapshotRepository portfolioSnapshotRepository;

    @Test
    void findByWalletIdOrdersByCreatedAtDescending() throws InterruptedException {
        Wallet wallet = walletRepository.saveAndFlush(Wallet.builder().address("0x" + "d".repeat(40)).build());

        PortfolioSnapshot older =
                portfolioSnapshotRepository.saveAndFlush(
                        PortfolioSnapshot.builder().wallet(wallet).ethBalance(new BigDecimal("1.0")).build());
        Thread.sleep(5);
        PortfolioSnapshot newer =
                portfolioSnapshotRepository.saveAndFlush(
                        PortfolioSnapshot.builder().wallet(wallet).ethBalance(new BigDecimal("2.0")).build());

        List<PortfolioSnapshot> result =
                portfolioSnapshotRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId());

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(newer.getId());
        assertThat(result.get(1).getId()).isEqualTo(older.getId());
    }

    @Test
    void findByWalletIdReturnsEmptyForUnknownWallet() {
        assertThat(portfolioSnapshotRepository.findByWalletIdOrderByCreatedAtDesc(UUID.randomUUID())).isEmpty();
    }

    @Test
    void createdAtIsPopulatedAfterFlush() {
        Wallet wallet = walletRepository.saveAndFlush(Wallet.builder().address("0x" + "5".repeat(40)).build());

        PortfolioSnapshot snapshot =
                portfolioSnapshotRepository.saveAndFlush(
                        PortfolioSnapshot.builder().wallet(wallet).ethBalance(BigDecimal.ONE).build());

        assertThat(snapshot.getCreatedAt()).isNotNull();
        assertThat(snapshot.getId()).isNotNull();
    }
}
