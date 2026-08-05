package com.chainfolio.pricing;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "coingecko")
public record CoinGeckoProperties(String apiKey) {}
