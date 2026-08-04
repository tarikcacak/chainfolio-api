package com.chainfolio.blockchain.pricing;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Wraps Alchemy's Prices API. Unlike BlockchainClient, failures here degrade gracefully (missing
 * prices, not exceptions) — a portfolio without USD values is still useful; one shouldn't fail to
 * capture a snapshot just because pricing is temporarily unavailable.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PricingClient {

    /** Alchemy's by-address endpoint rejects requests with more than 25 addresses. */
    private static final int MAX_ADDRESSES_PER_REQUEST = 25;

    private final RestClient pricingRestClient;

    @Value("${alchemy.network}")
    private String network;

    public Map<String, BigDecimal> getUsdPrices(List<String> contractAddresses) {
        Map<String, BigDecimal> prices = new HashMap<>();
        for (List<String> batch : partition(contractAddresses, MAX_ADDRESSES_PER_REQUEST)) {
            prices.putAll(fetchBatch(batch));
        }
        return prices;
    }

    public BigDecimal getEthUsdPrice() {
        try {
            SymbolPricesResponse response =
                    pricingRestClient
                            .get()
                            .uri(uriBuilder -> uriBuilder.path("/tokens/by-symbol").queryParam("symbols", "ETH").build())
                            .retrieve()
                            .body(SymbolPricesResponse.class);

            if (response == null || response.data().isEmpty()) {
                return null;
            }
            return parseUsdPrice(response.data().get(0).prices(), response.data().get(0).error()).orElse(null);
        } catch (RestClientException e) {
            log.warn("Failed to fetch ETH price: {}", e.getMessage());
            return null;
        }
    }

    private Map<String, BigDecimal> fetchBatch(List<String> contractAddresses) {
        List<Map<String, String>> addresses =
                contractAddresses.stream().map(address -> Map.of("network", network, "address", address)).toList();

        TokenPricesResponse response;
        try {
            response =
                    pricingRestClient
                            .post()
                            .uri("/tokens/by-address")
                            .body(Map.of("addresses", addresses))
                            .retrieve()
                            .body(TokenPricesResponse.class);
        } catch (RestClientException e) {
            log.warn("Failed to fetch token prices for {} addresses: {}", contractAddresses.size(), e.getMessage());
            return Map.of();
        }

        if (response == null) {
            return Map.of();
        }

        Map<String, BigDecimal> prices = new HashMap<>();
        for (TokenPriceResult result : response.data()) {
            parseUsdPrice(result.prices(), result.error())
                    .ifPresent(price -> prices.put(result.address().toLowerCase(), price));
        }
        return prices;
    }

    private Optional<BigDecimal> parseUsdPrice(List<PriceEntry> prices, PriceError error) {
        if (error != null || prices == null) {
            return Optional.empty();
        }
        return prices.stream()
                .filter(entry -> "usd".equalsIgnoreCase(entry.currency()))
                .map(entry -> new BigDecimal(entry.value()))
                .findFirst();
    }

    private static List<List<String>> partition(List<String> list, int size) {
        List<List<String>> chunks = new ArrayList<>();
        for (int i = 0; i < list.size(); i += size) {
            chunks.add(list.subList(i, Math.min(i + size, list.size())));
        }
        return chunks;
    }
}
