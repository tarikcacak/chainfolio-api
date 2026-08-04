package com.chainfolio.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.chainfolio.blockchain.BlockchainClient;
import com.chainfolio.dto.PortfolioSnapshotDto;
import com.chainfolio.dto.PortfolioSnapshotSummaryDto;
import com.chainfolio.dto.TokenBalanceDto;
import com.chainfolio.entity.PortfolioSnapshot;
import com.chainfolio.entity.TokenBalance;
import com.chainfolio.entity.Wallet;
import com.chainfolio.exception.InvalidWalletAddressException;
import com.chainfolio.exception.WalletNotFoundException;
import com.chainfolio.mapper.PortfolioMapper;
import com.chainfolio.repository.PortfolioSnapshotRepository;
import com.chainfolio.repository.TokenBalanceRepository;
import com.chainfolio.repository.WalletRepository;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    private static final String WALLET_ADDRESS = "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045";

    @Mock private BlockchainClient blockchainClient;
    @Mock private TokenService tokenService;
    @Mock private SnapshotService snapshotService;
    @Mock private WalletRepository walletRepository;
    @Mock private PortfolioSnapshotRepository portfolioSnapshotRepository;
    @Mock private TokenBalanceRepository tokenBalanceRepository;
    @Mock private PortfolioMapper portfolioMapper;

    private PortfolioService portfolioService;

    @BeforeEach
    void setUp() {
        portfolioService =
                new PortfolioService(
                        blockchainClient,
                        tokenService,
                        snapshotService,
                        walletRepository,
                        portfolioSnapshotRepository,
                        tokenBalanceRepository,
                        portfolioMapper);
    }

    @Test
    void captureSnapshotRejectsInvalidAddressBeforeTouchingChainOrDb() {
        given(blockchainClient.isValidAddress("bad")).willReturn(false);

        assertThatThrownBy(() -> portfolioService.captureSnapshot("bad"))
                .isInstanceOf(InvalidWalletAddressException.class);

        verifyNoInteractions(walletRepository, tokenService, snapshotService);
    }

    @Test
    void captureSnapshotReusesExistingWalletAndConvertsWeiToEther() {
        Wallet wallet = Wallet.builder().id(UUID.randomUUID()).address(WALLET_ADDRESS).build();
        PortfolioSnapshot snapshot = PortfolioSnapshot.builder().id(UUID.randomUUID()).wallet(wallet).build();
        List<TokenBalanceDto> tokenDtos = List.of();
        List<TokenBalance> tokenEntities = List.of();
        PortfolioSnapshotDto expectedDto =
                new PortfolioSnapshotDto(
                        snapshot.getId(), wallet.getId(), WALLET_ADDRESS, new BigDecimal("1.5"), null, null, List.of());

        given(blockchainClient.isValidAddress(WALLET_ADDRESS)).willReturn(true);
        given(walletRepository.findByAddress(WALLET_ADDRESS)).willReturn(Optional.of(wallet));
        // 1.5 ETH in wei
        given(blockchainClient.getEthBalance(WALLET_ADDRESS))
                .willReturn(BigInteger.valueOf(1_500_000_000_000_000_000L));
        given(tokenService.getTokenBalances(WALLET_ADDRESS)).willReturn(tokenDtos);
        given(snapshotService.save(eq(wallet), any(BigDecimal.class), any(), eq(tokenDtos)))
                .willReturn(new SavedSnapshot(snapshot, tokenEntities));
        given(portfolioMapper.toDto(snapshot, tokenEntities)).willReturn(expectedDto);

        PortfolioSnapshotDto result = portfolioService.captureSnapshot(WALLET_ADDRESS);

        assertThat(result).isEqualTo(expectedDto);
        verify(walletRepository, never()).save(any());

        ArgumentCaptor<BigDecimal> ethBalanceCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(snapshotService).save(eq(wallet), ethBalanceCaptor.capture(), any(), eq(tokenDtos));
        assertThat(ethBalanceCaptor.getValue()).isEqualByComparingTo("1.5");
    }

    @Test
    void captureSnapshotComputesTotalUsdFromEthAndTokenValues() {
        Wallet wallet = Wallet.builder().id(UUID.randomUUID()).address(WALLET_ADDRESS).build();
        PortfolioSnapshot snapshot = PortfolioSnapshot.builder().id(UUID.randomUUID()).wallet(wallet).build();
        TokenBalanceDto priced =
                new TokenBalanceDto(
                        UUID.randomUUID(), "USDC", "0xc1", BigDecimal.TEN, new BigDecimal("1"), new BigDecimal("10"));
        TokenBalanceDto unpriced =
                new TokenBalanceDto(UUID.randomUUID(), "MYSTERY", "0xc2", BigDecimal.ONE, null, null);
        List<TokenBalanceDto> tokenDtos = List.of(priced, unpriced);

        given(blockchainClient.isValidAddress(WALLET_ADDRESS)).willReturn(true);
        given(walletRepository.findByAddress(WALLET_ADDRESS)).willReturn(Optional.of(wallet));
        // 2 ETH in wei
        given(blockchainClient.getEthBalance(WALLET_ADDRESS))
                .willReturn(BigInteger.valueOf(2_000_000_000_000_000_000L));
        given(tokenService.getTokenBalances(WALLET_ADDRESS)).willReturn(tokenDtos);
        given(tokenService.getEthUsdPrice()).willReturn(new BigDecimal("3000"));
        given(snapshotService.save(eq(wallet), any(BigDecimal.class), any(), eq(tokenDtos)))
                .willReturn(new SavedSnapshot(snapshot, List.of()));
        given(portfolioMapper.toDto(snapshot, List.of()))
                .willReturn(
                        new PortfolioSnapshotDto(
                                snapshot.getId(), wallet.getId(), WALLET_ADDRESS, BigDecimal.ZERO, null, null, List.of()));

        portfolioService.captureSnapshot(WALLET_ADDRESS);

        // total = 2 ETH * $3000 + $10 (priced token) = $6010; unpriced token contributes nothing
        ArgumentCaptor<BigDecimal> totalUsdCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(snapshotService).save(eq(wallet), any(BigDecimal.class), totalUsdCaptor.capture(), eq(tokenDtos));
        assertThat(totalUsdCaptor.getValue()).isEqualByComparingTo("6010");
    }

    @Test
    void captureSnapshotLeavesTotalUsdNullWhenNothingCouldBePriced() {
        Wallet wallet = Wallet.builder().id(UUID.randomUUID()).address(WALLET_ADDRESS).build();
        PortfolioSnapshot snapshot = PortfolioSnapshot.builder().id(UUID.randomUUID()).wallet(wallet).build();
        List<TokenBalanceDto> tokenDtos = List.of();

        given(blockchainClient.isValidAddress(WALLET_ADDRESS)).willReturn(true);
        given(walletRepository.findByAddress(WALLET_ADDRESS)).willReturn(Optional.of(wallet));
        given(blockchainClient.getEthBalance(WALLET_ADDRESS)).willReturn(BigInteger.ONE);
        given(tokenService.getTokenBalances(WALLET_ADDRESS)).willReturn(tokenDtos);
        given(tokenService.getEthUsdPrice()).willReturn(null);
        given(snapshotService.save(eq(wallet), any(BigDecimal.class), any(), eq(tokenDtos)))
                .willReturn(new SavedSnapshot(snapshot, List.of()));
        given(portfolioMapper.toDto(snapshot, List.of()))
                .willReturn(
                        new PortfolioSnapshotDto(
                                snapshot.getId(), wallet.getId(), WALLET_ADDRESS, BigDecimal.ZERO, null, null, List.of()));

        portfolioService.captureSnapshot(WALLET_ADDRESS);

        ArgumentCaptor<BigDecimal> totalUsdCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(snapshotService).save(eq(wallet), any(BigDecimal.class), totalUsdCaptor.capture(), eq(tokenDtos));
        assertThat(totalUsdCaptor.getValue()).isNull();
    }

    @Test
    void captureSnapshotCreatesWalletWhenNotSeenBefore() {
        Wallet newWallet = Wallet.builder().id(UUID.randomUUID()).address(WALLET_ADDRESS).build();
        PortfolioSnapshot snapshot = PortfolioSnapshot.builder().id(UUID.randomUUID()).wallet(newWallet).build();

        given(blockchainClient.isValidAddress(WALLET_ADDRESS)).willReturn(true);
        given(walletRepository.findByAddress(WALLET_ADDRESS)).willReturn(Optional.empty());
        given(walletRepository.save(any(Wallet.class))).willReturn(newWallet);
        given(blockchainClient.getEthBalance(WALLET_ADDRESS)).willReturn(BigInteger.ZERO);
        given(tokenService.getTokenBalances(WALLET_ADDRESS)).willReturn(List.of());
        given(snapshotService.save(eq(newWallet), any(BigDecimal.class), any(), eq(List.of())))
                .willReturn(new SavedSnapshot(snapshot, List.of()));
        given(portfolioMapper.toDto(snapshot, List.of()))
                .willReturn(
                        new PortfolioSnapshotDto(
                                snapshot.getId(), newWallet.getId(), WALLET_ADDRESS, BigDecimal.ZERO, null, null, List.of()));

        portfolioService.captureSnapshot(WALLET_ADDRESS);

        ArgumentCaptor<Wallet> walletCaptor = ArgumentCaptor.forClass(Wallet.class);
        verify(walletRepository).save(walletCaptor.capture());
        assertThat(walletCaptor.getValue().getAddress()).isEqualTo(WALLET_ADDRESS);
    }

    @Test
    void getLatestSnapshotReturnsMostRecentSnapshot() {
        Wallet wallet = Wallet.builder().id(UUID.randomUUID()).address(WALLET_ADDRESS).build();
        PortfolioSnapshot snapshot = PortfolioSnapshot.builder().id(UUID.randomUUID()).wallet(wallet).build();
        List<TokenBalance> tokenBalances = List.of();
        PortfolioSnapshotDto expectedDto =
                new PortfolioSnapshotDto(
                        snapshot.getId(), wallet.getId(), WALLET_ADDRESS, BigDecimal.ONE, null, Instant.now(), List.of());

        given(blockchainClient.isValidAddress(WALLET_ADDRESS)).willReturn(true);
        given(walletRepository.findByAddress(WALLET_ADDRESS)).willReturn(Optional.of(wallet));
        given(portfolioSnapshotRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId()))
                .willReturn(List.of(snapshot));
        given(tokenBalanceRepository.findBySnapshotId(snapshot.getId())).willReturn(tokenBalances);
        given(portfolioMapper.toDto(snapshot, tokenBalances)).willReturn(expectedDto);

        assertThat(portfolioService.getLatestSnapshot(WALLET_ADDRESS)).isEqualTo(expectedDto);
    }

    @Test
    void getLatestSnapshotThrowsWhenWalletUnknown() {
        given(blockchainClient.isValidAddress(WALLET_ADDRESS)).willReturn(true);
        given(walletRepository.findByAddress(WALLET_ADDRESS)).willReturn(Optional.empty());

        assertThatThrownBy(() -> portfolioService.getLatestSnapshot(WALLET_ADDRESS))
                .isInstanceOf(WalletNotFoundException.class);
    }

    @Test
    void getLatestSnapshotThrowsWhenWalletHasNoSnapshotYet() {
        Wallet wallet = Wallet.builder().id(UUID.randomUUID()).address(WALLET_ADDRESS).build();
        given(blockchainClient.isValidAddress(WALLET_ADDRESS)).willReturn(true);
        given(walletRepository.findByAddress(WALLET_ADDRESS)).willReturn(Optional.of(wallet));
        given(portfolioSnapshotRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId())).willReturn(List.of());

        assertThatThrownBy(() -> portfolioService.getLatestSnapshot(WALLET_ADDRESS))
                .isInstanceOf(WalletNotFoundException.class);
    }

    @Test
    void getHistoryMapsAllSnapshotsToSummaries() {
        Wallet wallet = Wallet.builder().id(UUID.randomUUID()).address(WALLET_ADDRESS).build();
        PortfolioSnapshot snapshot1 = PortfolioSnapshot.builder().id(UUID.randomUUID()).wallet(wallet).build();
        PortfolioSnapshot snapshot2 = PortfolioSnapshot.builder().id(UUID.randomUUID()).wallet(wallet).build();
        PortfolioSnapshotSummaryDto summary1 =
                new PortfolioSnapshotSummaryDto(snapshot1.getId(), BigDecimal.ONE, null, Instant.now());
        PortfolioSnapshotSummaryDto summary2 =
                new PortfolioSnapshotSummaryDto(snapshot2.getId(), BigDecimal.TEN, null, Instant.now());

        given(blockchainClient.isValidAddress(WALLET_ADDRESS)).willReturn(true);
        given(walletRepository.findByAddress(WALLET_ADDRESS)).willReturn(Optional.of(wallet));
        given(portfolioSnapshotRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId()))
                .willReturn(List.of(snapshot1, snapshot2));
        given(portfolioMapper.toSummaryDto(snapshot1)).willReturn(summary1);
        given(portfolioMapper.toSummaryDto(snapshot2)).willReturn(summary2);

        assertThat(portfolioService.getHistory(WALLET_ADDRESS)).containsExactly(summary1, summary2);
    }

    @Test
    void getHistoryThrowsForInvalidAddress() {
        given(blockchainClient.isValidAddress("bad")).willReturn(false);

        assertThatThrownBy(() -> portfolioService.getHistory("bad"))
                .isInstanceOf(InvalidWalletAddressException.class);
    }
}
