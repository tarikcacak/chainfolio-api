package com.chainfolio.pricing.dto;

import java.math.BigDecimal;

/** CoinGecko market data merged in for one token, keyed externally by contract address. */
public record PricedToken(String name, BigDecimal priceUsd, String iconUrl) {}
