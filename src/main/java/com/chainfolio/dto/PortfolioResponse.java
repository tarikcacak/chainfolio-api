package com.chainfolio.dto;

import java.math.BigDecimal;
import java.util.List;

public record PortfolioResponse(String wallet, BigDecimal ethBalance, List<TokenBalanceDto> tokens) {}
