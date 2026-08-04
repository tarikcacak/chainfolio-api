package com.chainfolio.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.chainfolio.dto.WalletDto;
import com.chainfolio.entity.Wallet;
import com.chainfolio.repository.WalletRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock private WalletRepository walletRepository;

    private WalletService walletService;

    @BeforeEach
    void setUp() {
        walletService = new WalletService(walletRepository);
    }

    @Test
    void mapsRecentWalletsToDtos() {
        Instant createdAt = Instant.now();
        Wallet wallet = Wallet.builder().id(UUID.randomUUID()).address("0xabc").createdAt(createdAt).build();
        given(walletRepository.findTop20ByOrderByCreatedAtDesc()).willReturn(List.of(wallet));

        List<WalletDto> result = walletService.getRecentWallets();

        assertThat(result).containsExactly(new WalletDto(wallet.getId(), "0xabc", createdAt));
    }

    @Test
    void returnsEmptyListWhenNoWalletsExist() {
        given(walletRepository.findTop20ByOrderByCreatedAtDesc()).willReturn(List.of());

        assertThat(walletService.getRecentWallets()).isEmpty();
    }
}
