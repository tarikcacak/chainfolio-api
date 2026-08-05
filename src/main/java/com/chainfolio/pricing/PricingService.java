package com.chainfolio.pricing;

import com.chainfolio.exception.CoinGeckoException;
import com.chainfolio.pricing.dto.CoinMarketData;
import com.chainfolio.pricing.dto.PricedToken;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Prices ERC-20 tokens and ETH in USD via CoinGecko. Like the id mapping, failures degrade
 * gracefully (missing prices, not exceptions) — a portfolio without USD values is still useful;
 * one shouldn't fail to capture a snapshot just because pricing is temporarily unavailable.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PricingService {

    private static final String ETH_COINGECKO_ID = "ethereum";

    /** CoinGecko's /coins/markets response is capped at this many entries per request. */
    private static final int MAX_IDS_PER_REQUEST = 250;

    private final CoinGeckoClient coinGeckoClient;
    private final CoinGeckoIdMappingService idMappingService;

    /**
     * Batches every contract into a single (chunked) /coins/markets call. Contracts with no
     * CoinGecko mapping, or no price data once mapped, are simply absent from the result.
     */
    public Map<String, PricedToken> getTokenPrices(List<String> contractAddresses) {
        Map<String, String> idsByContract = new HashMap<>();
        for (String contract : contractAddresses) {
            idMappingService.findCoinGeckoId(contract).ifPresent(id -> idsByContract.put(contract.toLowerCase(), id));
        }

        if (idsByContract.isEmpty()) {
            return Map.of();
        }

        Set<String> uniqueIds = new HashSet<>(idsByContract.values());
        Map<String, CoinMarketData> marketDataById = fetchMarkets(List.copyOf(uniqueIds));

        Map<String, PricedToken> prices = new HashMap<>();
        idsByContract.forEach(
                (contract, id) -> {
                    CoinMarketData data = marketDataById.get(id);
                    if (data != null && data.currentPrice() != null) {
                        prices.put(contract, new PricedToken(data.name(), data.currentPrice(), data.image()));
                    }
                });
        return prices;
    }

    public BigDecimal getEthUsdPrice() {
        CoinMarketData eth = fetchMarkets(List.of(ETH_COINGECKO_ID)).get(ETH_COINGECKO_ID);
        return eth == null ? null : eth.currentPrice();
    }

    /**
     * Full CoinGecko market data for a single token, for an on-demand "token details" lookup.
     * Empty means the contract has no CoinGecko listing at all — a normal, expected outcome, not
     * an error. Unlike {@link #getTokenPrices} and {@link #getEthUsdPrice}, a CoinGecko API
     * failure here is NOT swallowed: this is a single, user-initiated lookup (not part of a bulk
     * portfolio sync), so the caller should know CoinGecko is unavailable rather than silently
     * getting nothing back.
     */
    public Optional<CoinMarketData> getTokenDetails(String contractAddress) {
        Optional<String> coinGeckoId = idMappingService.findCoinGeckoId(contractAddress);
        if (coinGeckoId.isEmpty()) {
            return Optional.empty();
        }
        return coinGeckoClient.getMarkets(List.of(coinGeckoId.get())).stream().findFirst();
    }

    private Map<String, CoinMarketData> fetchMarkets(List<String> coinGeckoIds) {
        Map<String, CoinMarketData> result = new HashMap<>();
        for (int i = 0; i < coinGeckoIds.size(); i += MAX_IDS_PER_REQUEST) {
            List<String> batch = coinGeckoIds.subList(i, Math.min(i + MAX_IDS_PER_REQUEST, coinGeckoIds.size()));
            try {
                for (CoinMarketData data : coinGeckoClient.getMarkets(batch)) {
                    result.put(data.id(), data);
                }
            } catch (CoinGeckoException e) {
                log.warn("Failed to fetch CoinGecko market data for {} ids: {}", batch.size(), e.getMessage());
            }
        }
        return result;
    }
}
