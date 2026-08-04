package com.chainfolio.service;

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
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PortfolioService {

    private static final int WEI_PER_ETHER_SCALE = 18;

    private final BlockchainClient blockchainClient;
    private final TokenService tokenService;
    private final SnapshotService snapshotService;
    private final WalletRepository walletRepository;
    private final PortfolioSnapshotRepository portfolioSnapshotRepository;
    private final TokenBalanceRepository tokenBalanceRepository;
    private final PortfolioMapper portfolioMapper;

    @Transactional
    public PortfolioSnapshotDto captureSnapshot(String walletAddress) {
        if (!blockchainClient.isValidAddress(walletAddress)) {
            throw new InvalidWalletAddressException("Invalid wallet address: " + walletAddress);
        }

        Wallet wallet = findOrCreateWallet(walletAddress);

        BigInteger ethBalanceWei = blockchainClient.getEthBalance(walletAddress);
        List<TokenBalanceDto> tokenBalanceDtos = tokenService.getTokenBalances(walletAddress);

        SavedSnapshot saved = snapshotService.save(wallet, toEther(ethBalanceWei), tokenBalanceDtos);

        return portfolioMapper.toDto(saved.snapshot(), saved.tokenBalances());
    }

    @Transactional(readOnly = true)
    public PortfolioSnapshotDto getLatestSnapshot(String walletAddress) {
        Wallet wallet = requireWallet(walletAddress);

        PortfolioSnapshot snapshot =
                portfolioSnapshotRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId()).stream()
                        .findFirst()
                        .orElseThrow(
                                () ->
                                        new WalletNotFoundException(
                                                "No portfolio data yet for wallet %s. POST /refresh first."
                                                        .formatted(walletAddress)));

        List<TokenBalance> tokenBalances = tokenBalanceRepository.findBySnapshotId(snapshot.getId());
        return portfolioMapper.toDto(snapshot, tokenBalances);
    }

    @Transactional(readOnly = true)
    public List<PortfolioSnapshotSummaryDto> getHistory(String walletAddress) {
        Wallet wallet = requireWallet(walletAddress);

        return portfolioSnapshotRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId()).stream()
                .map(portfolioMapper::toSummaryDto)
                .toList();
    }

    private Wallet requireWallet(String walletAddress) {
        if (!blockchainClient.isValidAddress(walletAddress)) {
            throw new InvalidWalletAddressException("Invalid wallet address: " + walletAddress);
        }
        return walletRepository
                .findByAddress(walletAddress)
                .orElseThrow(
                        () -> new WalletNotFoundException("Unknown wallet: " + walletAddress));
    }

    private Wallet findOrCreateWallet(String walletAddress) {
        return walletRepository
                .findByAddress(walletAddress)
                .orElseGet(() -> walletRepository.save(Wallet.builder().address(walletAddress).build()));
    }

    private BigDecimal toEther(BigInteger wei) {
        return new BigDecimal(wei).movePointLeft(WEI_PER_ETHER_SCALE);
    }
}
