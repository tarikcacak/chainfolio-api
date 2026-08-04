package com.chainfolio.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chainfolio.TestcontainersConfiguration;
import com.chainfolio.entity.Wallet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class WalletRepositoryTest {

    @Autowired private WalletRepository walletRepository;

    @Test
    void findByAddressReturnsMatchingWalletCaseSensitively() {
        walletRepository.save(Wallet.builder().address("0x" + "a".repeat(40)).build());

        assertThat(walletRepository.findByAddress("0x" + "a".repeat(40))).isPresent();
        assertThat(walletRepository.findByAddress("0x" + "b".repeat(40))).isEmpty();
    }

    @Test
    void findTop20CapsResultsAtTwenty() {
        for (int i = 0; i < 25; i++) {
            walletRepository.save(Wallet.builder().address("0x" + String.format("%040d", i)).build());
        }

        List<Wallet> recent = walletRepository.findTop20ByOrderByCreatedAtDesc();

        assertThat(recent).hasSize(20);
    }

    @Test
    void addressMustBeUnique() {
        walletRepository.saveAndFlush(Wallet.builder().address("0x" + "c".repeat(40)).build());

        assertThatThrownBy(
                        () ->
                                walletRepository.saveAndFlush(
                                        Wallet.builder().address("0x" + "c".repeat(40)).build()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
