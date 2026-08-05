package com.chainfolio.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TokenDetailsDto(
        String contract,
        String symbol,
        String name,
        String iconUrl,
        BigDecimal priceUsd,
        BigDecimal marketCap,
        Integer marketCapRank,
        BigDecimal fullyDilutedValuation,
        BigDecimal totalVolume,
        BigDecimal high24h,
        BigDecimal low24h,
        BigDecimal priceChange24h,
        BigDecimal priceChangePercentage24h,
        BigDecimal marketCapChange24h,
        BigDecimal marketCapChangePercentage24h,
        BigDecimal circulatingSupply,
        BigDecimal totalSupply,
        BigDecimal maxSupply,
        BigDecimal ath,
        BigDecimal athChangePercentage,
        Instant athDate,
        BigDecimal atl,
        BigDecimal atlChangePercentage,
        Instant atlDate,
        Instant lastUpdated) {}
