package com.chainfolio.service;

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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class TokenService {

    private static final BigDecimal MAX_STORABLE_BALANCE = BigDecimal.TEN.pow(20);

    private static final int MAX_SYMBOL_LENGTH = 20;

    private final BlockchainClient blockchainClient;
    private final PricingService pricingService;

    public List<TokenBalanceDto> getTokenBalances(String wallet) {
        List<TokenBalanceDto> normalized =
                blockchainClient.getTokenBalances(wallet).stream()
                        .map(raw -> normalize(wallet, raw))
                        .flatMap(Optional::stream)
                        .toList();

        if (normalized.isEmpty()) {
            return normalized;
        }

        Map<String, PricedToken> pricedTokens =
                pricingService.getTokenPrices(normalized.stream().map(TokenBalanceDto::contract).toList());

        return normalized.stream().map(dto -> withPrice(dto, pricedTokens)).toList();
    }

    public BigDecimal getEthUsdPrice() {
        return pricingService.getEthUsdPrice();
    }

    public TokenDetailsDto getTokenDetails(String contract) {
        if (!blockchainClient.isValidAddress(contract)) {
            throw new InvalidWalletAddressException("Invalid address: " + contract);
        }

        CoinMarketData data =
                pricingService
                        .getTokenDetails(contract)
                        .orElseThrow(
                                () ->
                                        new TokenNotFoundException(
                                                "No CoinGecko listing found for contract: " + contract));

        return toDetailsDto(contract, data);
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

        return Optional.of(new TokenBalanceDto(null, symbol, null, raw.contractAddress(), balance, null, null, null));
    }

    private TokenBalanceDto withPrice(TokenBalanceDto dto, Map<String, PricedToken> pricedTokens) {
        PricedToken priced = pricedTokens.get(dto.contract().toLowerCase());
        if (priced == null) {
            return dto;
        }
        BigDecimal valueUsd = dto.balance().multiply(priced.priceUsd());
        return new TokenBalanceDto(
                dto.id(), dto.symbol(), priced.name(), dto.contract(), dto.balance(), priced.priceUsd(), valueUsd,
                priced.iconUrl());
    }

    private String truncate(String value, int maxLength) {
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    private TokenDetailsDto toDetailsDto(String contract, CoinMarketData data) {
        return new TokenDetailsDto(
                contract,
                data.symbol(),
                data.name(),
                data.image(),
                data.currentPrice(),
                data.marketCap(),
                data.marketCapRank(),
                data.fullyDilutedValuation(),
                data.totalVolume(),
                data.high24h(),
                data.low24h(),
                data.priceChange24h(),
                data.priceChangePercentage24h(),
                data.marketCapChange24h(),
                data.marketCapChangePercentage24h(),
                data.circulatingSupply(),
                data.totalSupply(),
                data.maxSupply(),
                data.ath(),
                data.athChangePercentage(),
                data.athDate(),
                data.atl(),
                data.atlChangePercentage(),
                data.atlDate(),
                data.lastUpdated());
    }
}
