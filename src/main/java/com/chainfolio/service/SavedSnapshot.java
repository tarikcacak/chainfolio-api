package com.chainfolio.service;

import com.chainfolio.entity.PortfolioSnapshot;
import com.chainfolio.entity.TokenBalance;
import java.util.List;

record SavedSnapshot(PortfolioSnapshot snapshot, List<TokenBalance> tokenBalances) {}
