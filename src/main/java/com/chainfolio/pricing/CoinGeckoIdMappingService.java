package com.chainfolio.pricing;

import com.chainfolio.exception.CoinGeckoException;
import com.chainfolio.pricing.dto.CoinListEntry;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Lazily loads and memoizes the contractAddress -&gt; CoinGecko id mapping on first use, rather than
 * blocking application startup on a ~18k-entry CoinGecko response. A failed load is not cached, so
 * the next lookup retries — this double-checked-locking cache is intentionally the simplest thing
 * that works; swapping it for a proper TTL'd cache (Caffeine, etc.) later is a one-method change.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CoinGeckoIdMappingService {

    private static final String ETHEREUM_PLATFORM = "ethereum";

    private final CoinGeckoClient coinGeckoClient;

    private volatile Map<String, String> contractToCoinGeckoId;

    public Optional<String> findCoinGeckoId(String contractAddress) {
        return Optional.ofNullable(mapping().get(contractAddress.toLowerCase()));
    }

    private Map<String, String> mapping() {
        Map<String, String> loaded = contractToCoinGeckoId;
        if (loaded != null) {
            return loaded;
        }
        synchronized (this) {
            loaded = contractToCoinGeckoId;
            if (loaded != null) {
                return loaded;
            }
            Optional<Map<String, String>> freshlyLoaded = loadMapping();
            if (freshlyLoaded.isEmpty()) {
                return Map.of();
            }
            contractToCoinGeckoId = freshlyLoaded.get();
            return contractToCoinGeckoId;
        }
    }

    private Optional<Map<String, String>> loadMapping() {
        try {
            Map<String, String> mapping = new HashMap<>();
            for (CoinListEntry entry : coinGeckoClient.getCoinList()) {
                String contractAddress = entry.platforms() == null ? null : entry.platforms().get(ETHEREUM_PLATFORM);
                if (contractAddress != null && !contractAddress.isBlank()) {
                    mapping.put(contractAddress.toLowerCase(), entry.id());
                }
            }
            log.info("Loaded {} contract-to-CoinGecko-id mappings", mapping.size());
            return Optional.of(mapping);
        } catch (CoinGeckoException e) {
            log.warn("Failed to load CoinGecko id mapping, will retry on next lookup: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
