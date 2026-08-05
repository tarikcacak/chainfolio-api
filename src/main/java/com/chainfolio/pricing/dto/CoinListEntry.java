package com.chainfolio.pricing.dto;

import java.util.Map;

/** One entry from CoinGecko's GET /coins/list?include_platform=true. */
public record CoinListEntry(String id, String symbol, String name, Map<String, String> platforms) {}
