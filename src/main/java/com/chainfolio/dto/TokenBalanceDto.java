package com.chainfolio.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TokenBalanceDto(
        UUID id,
        String symbol,
        String name,
        String contract,
        BigDecimal balance,
        BigDecimal priceUsd,
        BigDecimal valueUsd,
        String iconUrl) {}
