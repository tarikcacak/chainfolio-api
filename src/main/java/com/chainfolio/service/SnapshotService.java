package com.chainfolio.service;

import com.chainfolio.dto.TokenBalanceDto;
import com.chainfolio.entity.PortfolioSnapshot;
import com.chainfolio.entity.TokenBalance;
import com.chainfolio.entity.Wallet;
import com.chainfolio.mapper.PortfolioMapper;
import com.chainfolio.repository.PortfolioSnapshotRepository;
import com.chainfolio.repository.TokenBalanceRepository;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Responsible only for persistence — no blockchain calls, no validation, no orchestration. */
@Service
@RequiredArgsConstructor
public class SnapshotService {

    private final PortfolioSnapshotRepository portfolioSnapshotRepository;
    private final TokenBalanceRepository tokenBalanceRepository;
    private final PortfolioMapper portfolioMapper;

    @Transactional
    SavedSnapshot save(
            Wallet wallet, BigDecimal ethBalance, BigDecimal totalUsd, List<TokenBalanceDto> tokenBalanceDtos) {
        PortfolioSnapshot snapshot = savePortfolio(wallet, ethBalance, totalUsd);
        List<TokenBalance> tokenBalances = saveTokens(snapshot, tokenBalanceDtos);
        return new SavedSnapshot(snapshot, tokenBalances);
    }

    private PortfolioSnapshot savePortfolio(Wallet wallet, BigDecimal ethBalance, BigDecimal totalUsd) {
        // saveAndFlush so the generated id and @CreationTimestamp are populated on the returned
        // instance immediately, rather than only becoming visible once the transaction commits.
        return portfolioSnapshotRepository.saveAndFlush(
                PortfolioSnapshot.builder().wallet(wallet).ethBalance(ethBalance).totalUsd(totalUsd).build());
    }

    private List<TokenBalance> saveTokens(PortfolioSnapshot snapshot, List<TokenBalanceDto> tokenBalanceDtos) {
        List<TokenBalance> tokenBalances = tokenBalanceDtos.stream().map(portfolioMapper::toEntity).toList();
        tokenBalances.forEach(tokenBalance -> tokenBalance.setSnapshot(snapshot));
        return tokenBalanceRepository.saveAll(tokenBalances);
    }
}
