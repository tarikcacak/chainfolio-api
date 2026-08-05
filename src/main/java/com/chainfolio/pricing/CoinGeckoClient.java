package com.chainfolio.pricing;

import com.chainfolio.exception.CoinGeckoException;
import com.chainfolio.pricing.dto.CoinListEntry;
import com.chainfolio.pricing.dto.CoinMarketData;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** The only class that talks to CoinGecko. */
@Component
@RequiredArgsConstructor
public class CoinGeckoClient {

    private final RestClient coinGeckoRestClient;

    public List<CoinListEntry> getCoinList() {
        try {
            CoinListEntry[] response =
                    coinGeckoRestClient
                            .get()
                            .uri(
                                    uriBuilder ->
                                            uriBuilder.path("/coins/list").queryParam("include_platform", true).build())
                            .retrieve()
                            .body(CoinListEntry[].class);
            return response == null ? List.of() : List.of(response);
        } catch (RestClientException e) {
            throw new CoinGeckoException("Failed to fetch CoinGecko coin list", e);
        }
    }

    /** CoinGecko caps a single /coins/markets response at 250 entries — callers must chunk larger id lists. */
    public List<CoinMarketData> getMarkets(List<String> coinGeckoIds) {
        if (coinGeckoIds.isEmpty()) {
            return List.of();
        }
        try {
            CoinMarketData[] response =
                    coinGeckoRestClient
                            .get()
                            .uri(
                                    uriBuilder ->
                                            uriBuilder
                                                    .path("/coins/markets")
                                                    .queryParam("vs_currency", "usd")
                                                    .queryParam("ids", String.join(",", coinGeckoIds))
                                                    .queryParam("per_page", coinGeckoIds.size())
                                                    .build())
                            .retrieve()
                            .body(CoinMarketData[].class);
            return response == null ? List.of() : List.of(response);
        } catch (RestClientException e) {
            throw new CoinGeckoException(
                    "Failed to fetch CoinGecko market data for %d ids".formatted(coinGeckoIds.size()), e);
        }
    }
}
