package com.chainfolio.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.chainfolio.blockchain.BlockchainClient;
import com.chainfolio.blockchain.RawTokenBalance;
import com.chainfolio.dto.TokenBalanceDto;
import java.math.BigInteger;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    private static final String WALLET = "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045";

    @Mock private BlockchainClient blockchainClient;

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        tokenService = new TokenService(blockchainClient);
    }

    @Test
    void normalizesRawBalanceByDecimals() {
        given(blockchainClient.getTokenBalances(WALLET))
                .willReturn(List.of(new RawTokenBalance("0xcontract", "USDC", BigInteger.valueOf(1_500_000), 6)));

        List<TokenBalanceDto> result = tokenService.getTokenBalances(WALLET);

        assertThat(result).hasSize(1);
        TokenBalanceDto dto = result.get(0);
        assertThat(dto.symbol()).isEqualTo("USDC");
        assertThat(dto.contract()).isEqualTo("0xcontract");
        assertThat(dto.balance()).isEqualByComparingTo("1.5");
    }

    @Test
    void fallsBackToUnknownForBlankSymbol() {
        given(blockchainClient.getTokenBalances(WALLET))
                .willReturn(List.of(new RawTokenBalance("0xcontract", "", BigInteger.TEN, 0)));

        assertThat(tokenService.getTokenBalances(WALLET).get(0).symbol()).isEqualTo("UNKNOWN");
    }

    @Test
    void truncatesOverlongSymbolToColumnWidth() {
        String longSymbol = "A".repeat(50);
        given(blockchainClient.getTokenBalances(WALLET))
                .willReturn(List.of(new RawTokenBalance("0xcontract", longSymbol, BigInteger.ONE, 0)));

        assertThat(tokenService.getTokenBalances(WALLET).get(0).symbol()).hasSize(20);
    }

    @Test
    void filtersOutBalancesThatExceedStorableRange() {
        // normalizes to exactly 10^20 — at/above the NUMERIC(38,18) storable boundary
        given(blockchainClient.getTokenBalances(WALLET))
                .willReturn(List.of(new RawTokenBalance("0xspam", "SPAM", BigInteger.TEN.pow(25), 5)));

        assertThat(tokenService.getTokenBalances(WALLET)).isEmpty();
    }

    @Test
    void keepsBalancesJustUnderStorableRange() {
        given(blockchainClient.getTokenBalances(WALLET))
                .willReturn(
                        List.of(
                                new RawTokenBalance(
                                        "0xok", "OK", BigInteger.TEN.pow(25).subtract(BigInteger.ONE), 5)));

        assertThat(tokenService.getTokenBalances(WALLET)).hasSize(1);
    }
}
