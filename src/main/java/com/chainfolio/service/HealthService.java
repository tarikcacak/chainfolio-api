package com.chainfolio.service;

import com.chainfolio.blockchain.BlockchainClient;
import com.chainfolio.dto.HealthResponse;
import com.chainfolio.exception.BlockchainException;
import com.chainfolio.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class HealthService {

    private final BlockchainClient blockchainClient;
    private final WalletRepository walletRepository;

    public HealthResponse check() {
        String latestBlock = null;
        String alchemyStatus;
        try {
            latestBlock = blockchainClient.getLatestBlock();
            alchemyStatus = "UP";
        } catch (BlockchainException e) {
            log.warn("Alchemy health check failed: {}", e.getMessage());
            alchemyStatus = "DOWN";
        }

        String databaseStatus;
        try {
            walletRepository.count();
            databaseStatus = "UP";
        } catch (RuntimeException e) {
            // Broad on purpose: a broken connection pool can surface as CannotCreateTransactionException,
            // which is a sibling of DataAccessException, not a subtype — a health check must never throw.
            log.warn("Database health check failed: {}", e.getMessage());
            databaseStatus = "DOWN";
        }

        return new HealthResponse(alchemyStatus, databaseStatus, latestBlock);
    }
}
