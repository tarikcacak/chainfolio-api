package com.chainfolio.service;

import com.chainfolio.blockchain.BlockchainClient;
import com.chainfolio.blockchain.pricing.PricingClient;
import com.chainfolio.blockchain.RawTokenBalance;
import com.chainfolio.dto.TokenBalanceDto;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Owns everything about a wallet's ERC-20 holdings once the raw chain data comes back: turning
 * integer units into human-readable amounts, pricing them in USD, and shaping the result as DTOs.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TokenService {

    /** token_balance.balance is NUMERIC(38,18); values at or above 10^20 don't fit. */
    private static final BigDecimal MAX_STORABLE_BALANCE = BigDecimal.TEN.pow(20);

    /** token_balance.symbol is VARCHAR(20); some spam tokens abuse this field for long strings. */
    private static final int MAX_SYMBOL_LENGTH = 20;

    private final BlockchainClient blockchainClient;
    private final PricingClient pricingClient;

    public List<TokenBalanceDto> getTokenBalances(String wallet) {
        List<TokenBalanceDto> normalized =
                blockchainClient.getTokenBalances(wallet).stream()
                        .map(raw -> normalize(wallet, raw))
                        .flatMap(Optional::stream)
                        .toList();

        if (normalized.isEmpty()) {
            return normalized;
        }

        // One batched pricing call for every token held, instead of one call per token.
        Map<String, BigDecimal> usdPrices =
                pricingClient.getUsdPrices(normalized.stream().map(TokenBalanceDto::contract).toList());

        return normalized.stream().map(dto -> withPrice(dto, usdPrices)).toList();
    }

    public BigDecimal getEthUsdPrice() {
        return pricingClient.getEthUsdPrice();
    }

    private Optional<TokenBalanceDto> normalize(String wallet, RawTokenBalance raw) {
        BigDecimal balance = new BigDecimal(raw.rawBalance()).movePointLeft(raw.decimals());
        if (balance.abs().compareTo(MAX_STORABLE_BALANCE) >= 0) {
            log.warn(
                    "Skipping token {} for wallet {}: balance {} exceeds storable range (likely a spam token"
                            + " with a bogus supply/decimals)",
                    raw.contractAddress(),
                    wallet,
                    balance);
            return Optional.empty();
        }

        String symbol = raw.symbol().isBlank() ? "UNKNOWN" : truncate(raw.symbol(), MAX_SYMBOL_LENGTH);

        return Optional.of(new TokenBalanceDto(null, symbol, raw.contractAddress(), balance, null, null));
    }

    private TokenBalanceDto withPrice(TokenBalanceDto dto, Map<String, BigDecimal> usdPrices) {
        BigDecimal priceUsd = usdPrices.get(dto.contract().toLowerCase());
        BigDecimal valueUsd = priceUsd == null ? null : dto.balance().multiply(priceUsd);
        return new TokenBalanceDto(dto.id(), dto.symbol(), dto.contract(), dto.balance(), priceUsd, valueUsd);
    }

    private String truncate(String value, int maxLength) {
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
