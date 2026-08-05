package com.chainfolio.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.chainfolio.dto.TokenBalanceDto;
import com.chainfolio.entity.PortfolioSnapshot;
import com.chainfolio.entity.TokenBalance;
import com.chainfolio.entity.Wallet;
import com.chainfolio.mapper.PortfolioMapper;
import com.chainfolio.repository.PortfolioSnapshotRepository;
import com.chainfolio.repository.TokenBalanceRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SnapshotServiceTest {

    @Mock private PortfolioSnapshotRepository portfolioSnapshotRepository;
    @Mock private TokenBalanceRepository tokenBalanceRepository;
    @Mock private PortfolioMapper portfolioMapper;

    private SnapshotService snapshotService;

    @BeforeEach
    void setUp() {
        snapshotService = new SnapshotService(portfolioSnapshotRepository, tokenBalanceRepository, portfolioMapper);
    }

    @Test
    void saveFlushesPortfolioThenAttachesAndSavesTokens() {
        Wallet wallet = Wallet.builder().id(UUID.randomUUID()).address("0xabc").build();
        BigDecimal ethBalance = new BigDecimal("1.5");
        TokenBalanceDto tokenDto =
                new TokenBalanceDto(null, "USDC", null, "0xcontract", BigDecimal.TEN, null, null, null);
        TokenBalance tokenEntity =
                TokenBalance.builder().symbol("USDC").contract("0xcontract").balance(BigDecimal.TEN).build();
        PortfolioSnapshot savedSnapshot =
                PortfolioSnapshot.builder().id(UUID.randomUUID()).wallet(wallet).ethBalance(ethBalance).build();

        given(portfolioSnapshotRepository.saveAndFlush(any(PortfolioSnapshot.class))).willReturn(savedSnapshot);
        given(portfolioMapper.toEntity(tokenDto)).willReturn(tokenEntity);
        given(tokenBalanceRepository.saveAll(List.of(tokenEntity))).willReturn(List.of(tokenEntity));

        SavedSnapshot result = snapshotService.save(wallet, ethBalance, new BigDecimal("15"), List.of(tokenDto));

        assertThat(result.snapshot()).isEqualTo(savedSnapshot);
        assertThat(result.tokenBalances()).containsExactly(tokenEntity);
        assertThat(tokenEntity.getSnapshot()).isEqualTo(savedSnapshot);
        verify(portfolioSnapshotRepository).saveAndFlush(any(PortfolioSnapshot.class));
    }

    @Test
    void saveWithNoTokensStillSavesThePortfolio() {
        Wallet wallet = Wallet.builder().id(UUID.randomUUID()).address("0xabc").build();
        PortfolioSnapshot savedSnapshot = PortfolioSnapshot.builder().id(UUID.randomUUID()).wallet(wallet).build();

        given(portfolioSnapshotRepository.saveAndFlush(any(PortfolioSnapshot.class))).willReturn(savedSnapshot);
        given(tokenBalanceRepository.saveAll(List.of())).willReturn(List.of());

        SavedSnapshot result = snapshotService.save(wallet, BigDecimal.ZERO, null, List.of());

        assertThat(result.snapshot()).isEqualTo(savedSnapshot);
        assertThat(result.tokenBalances()).isEmpty();
    }
}
