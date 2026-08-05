package com.chainfolio.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;

import com.chainfolio.blockchain.BlockchainClient;
import com.chainfolio.blockchain.RawTokenBalance;
import com.chainfolio.dto.TokenBalanceDto;
import com.chainfolio.dto.TokenDetailsDto;
import com.chainfolio.exception.InvalidWalletAddressException;
import com.chainfolio.exception.TokenNotFoundException;
import com.chainfolio.pricing.PricingService;
import com.chainfolio.pricing.dto.CoinMarketData;
import com.chainfolio.pricing.dto.PricedToken;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    private static final String WALLET = "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045";

    @Mock private BlockchainClient blockchainClient;
    @Mock private PricingService pricingService;

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        tokenService = new TokenService(blockchainClient, pricingService);
        // Default: no prices found. Individual tests override this when pricing itself is under test.
        lenient().when(pricingService.getTokenPrices(any())).thenReturn(Map.of());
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

    @Test
    void mergesCoinGeckoDataIntoBalancesCaseInsensitively() {
        given(blockchainClient.getTokenBalances(WALLET))
                .willReturn(List.of(new RawTokenBalance("0xContract", "USDC", BigInteger.valueOf(2_000_000), 6)));
        given(pricingService.getTokenPrices(List.of("0xContract")))
                .willReturn(
                        Map.of(
                                "0xcontract",
                                new PricedToken("USD Coin", new BigDecimal("1.00"), "https://example.com/usdc.png")));

        TokenBalanceDto dto = tokenService.getTokenBalances(WALLET).get(0);

        assertThat(dto.name()).isEqualTo("USD Coin");
        assertThat(dto.priceUsd()).isEqualByComparingTo("1.00");
        assertThat(dto.valueUsd()).isEqualByComparingTo("2.00");
        assertThat(dto.iconUrl()).isEqualTo("https://example.com/usdc.png");
    }

    @Test
    void leavesPriceNameAndValueNullWhenTokenHasNoPrice() {
        given(blockchainClient.getTokenBalances(WALLET))
                .willReturn(List.of(new RawTokenBalance("0xcontract", "MYSTERY", BigInteger.ONE, 0)));

        TokenBalanceDto dto = tokenService.getTokenBalances(WALLET).get(0);

        assertThat(dto.name()).isNull();
        assertThat(dto.priceUsd()).isNull();
        assertThat(dto.valueUsd()).isNull();
        assertThat(dto.iconUrl()).isNull();
    }

    @Test
    void getEthUsdPriceDelegatesToPricingService() {
        given(pricingService.getEthUsdPrice()).willReturn(new BigDecimal("3000"));

        assertThat(tokenService.getEthUsdPrice()).isEqualByComparingTo("3000");
    }

    @Test
    void getTokenDetailsRejectsInvalidAddressBeforeCallingCoinGecko() {
        given(blockchainClient.isValidAddress("bad")).willReturn(false);

        assertThatThrownBy(() -> tokenService.getTokenDetails("bad"))
                .isInstanceOf(InvalidWalletAddressException.class);
    }

    @Test
    void getTokenDetailsThrowsNotFoundWhenNoCoinGeckoListing() {
        String contract = "0xcontract";
        given(blockchainClient.isValidAddress(contract)).willReturn(true);
        given(pricingService.getTokenDetails(contract)).willReturn(Optional.empty());

        assertThatThrownBy(() -> tokenService.getTokenDetails(contract))
                .isInstanceOf(TokenNotFoundException.class);
    }

    @Test
    void getTokenDetailsMapsFullCoinGeckoDataToDto() {
        String contract = "0xcontract";
        Instant athDate = Instant.parse("2025-08-24T11:21:03Z");
        Instant atlDate = Instant.parse("2015-10-19T16:00:00Z");
        Instant lastUpdated = Instant.parse("2026-08-04T17:10:20Z");
        CoinMarketData data =
                new CoinMarketData(
                        "usd-coin",
                        "usdc",
                        "USD Coin",
                        "https://example.com/usdc.png",
                        new BigDecimal("1.00"),
                        new BigDecimal("72000000000"),
                        5,
                        new BigDecimal("72100000000"),
                        new BigDecimal("10000000000"),
                        new BigDecimal("1.001"),
                        new BigDecimal("0.999"),
                        new BigDecimal("0.0001"),
                        new BigDecimal("0.01"),
                        new BigDecimal("100000"),
                        new BigDecimal("0.15"),
                        new BigDecimal("72000000000"),
                        new BigDecimal("72100000000"),
                        null,
                        new BigDecimal("1.17"),
                        new BigDecimal("-14.5"),
                        athDate,
                        new BigDecimal("0.87"),
                        new BigDecimal("14.9"),
                        atlDate,
                        lastUpdated);

        given(blockchainClient.isValidAddress(contract)).willReturn(true);
        given(pricingService.getTokenDetails(contract)).willReturn(Optional.of(data));

        TokenDetailsDto dto = tokenService.getTokenDetails(contract);

        assertThat(dto.contract()).isEqualTo(contract);
        assertThat(dto.symbol()).isEqualTo("usdc");
        assertThat(dto.name()).isEqualTo("USD Coin");
        assertThat(dto.iconUrl()).isEqualTo("https://example.com/usdc.png");
        assertThat(dto.priceUsd()).isEqualByComparingTo("1.00");
        assertThat(dto.marketCap()).isEqualByComparingTo("72000000000");
        assertThat(dto.marketCapRank()).isEqualTo(5);
        assertThat(dto.high24h()).isEqualByComparingTo("1.001");
        assertThat(dto.low24h()).isEqualByComparingTo("0.999");
        assertThat(dto.maxSupply()).isNull();
        assertThat(dto.ath()).isEqualByComparingTo("1.17");
        assertThat(dto.athDate()).isEqualTo(athDate);
        assertThat(dto.atl()).isEqualByComparingTo("0.87");
        assertThat(dto.atlDate()).isEqualTo(atlDate);
        assertThat(dto.lastUpdated()).isEqualTo(lastUpdated);
    }
}
