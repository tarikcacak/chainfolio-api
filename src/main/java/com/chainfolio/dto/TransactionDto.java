package com.chainfolio.dto;

import java.math.BigDecimal;
import java.math.BigInteger;

public record TransactionDto(
        String hash,
        String from,
        String to,
        String asset,
        BigDecimal value,
        BigInteger blockNumber) {}
