package com.chainfolio.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;

import com.chainfolio.blockchain.BlockchainClient;
import com.chainfolio.dto.HealthResponse;
import com.chainfolio.exception.BlockchainException;
import com.chainfolio.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.CannotCreateTransactionException;

@ExtendWith(MockitoExtension.class)
class HealthServiceTest {

    @Mock private BlockchainClient blockchainClient;
    @Mock private WalletRepository walletRepository;

    private HealthService healthService;

    @BeforeEach
    void setUp() {
        healthService = new HealthService(blockchainClient, walletRepository);
    }

    @Test
    void reportsUpWhenBothDependenciesAreHealthy() {
        given(blockchainClient.getLatestBlock()).willReturn("123");
        given(walletRepository.count()).willReturn(5L);

        assertThat(healthService.check()).isEqualTo(new HealthResponse("UP", "UP", "123"));
    }

    @Test
    void reportsAlchemyDownWithoutThrowing() {
        willThrow(new BlockchainException("boom")).given(blockchainClient).getLatestBlock();
        given(walletRepository.count()).willReturn(5L);

        HealthResponse result = healthService.check();

        assertThat(result.alchemy()).isEqualTo("DOWN");
        assertThat(result.database()).isEqualTo("UP");
        assertThat(result.latestBlock()).isNull();
    }

    @Test
    void reportsDatabaseDownForDataAccessException() {
        given(blockchainClient.getLatestBlock()).willReturn("123");
        willThrow(new DataAccessResourceFailureException("db down")).given(walletRepository).count();

        assertThat(healthService.check().database()).isEqualTo("DOWN");
    }

    @Test
    void reportsDatabaseDownForNonDataAccessTransactionFailure() {
        // Regression test: a broken connection pool can surface as CannotCreateTransactionException,
        // which is NOT a DataAccessException subtype — the health check must still catch it.
        given(blockchainClient.getLatestBlock()).willReturn("123");
        willThrow(new CannotCreateTransactionException("cannot create transaction"))
                .given(walletRepository)
                .count();

        assertThat(healthService.check().database()).isEqualTo("DOWN");
    }
}
