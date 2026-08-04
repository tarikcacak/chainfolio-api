package com.chainfolio.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PortfolioSnapshotSummaryDto(UUID id, BigDecimal ethBalance, BigDecimal totalUsd, Instant createdAt) {}
