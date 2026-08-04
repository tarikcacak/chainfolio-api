package com.chainfolio.service;

import com.chainfolio.blockchain.BlockchainClient;
import com.chainfolio.blockchain.RawTokenBalance;
import com.chainfolio.dto.TokenBalanceDto;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Owns everything about a wallet's ERC-20 holdings once the raw chain data comes back: turning
 * integer units into human-readable amounts and shaping the result as DTOs. Pricing (priceUsd /
 * valueUsd) will be layered in here once a price feed exists.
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

    public List<TokenBalanceDto> getTokenBalances(String wallet) {
        return blockchainClient.getTokenBalances(wallet).stream()
                .map(raw -> normalize(wallet, raw))
                .flatMap(Optional::stream)
                .toList();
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

    private String truncate(String value, int maxLength) {
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
