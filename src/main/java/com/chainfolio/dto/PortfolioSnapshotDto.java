package com.chainfolio.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PortfolioSnapshotDto(
        UUID id,
        UUID walletId,
        String walletAddress,
        BigDecimal ethBalance,
        BigDecimal totalUsd,
        Instant createdAt,
        List<TokenBalanceDto> tokenBalances) {}
