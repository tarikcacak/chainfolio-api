package com.chainfolio.mapper;

import com.chainfolio.dto.PortfolioResponse;
import com.chainfolio.dto.PortfolioSnapshotDto;
import com.chainfolio.dto.PortfolioSnapshotSummaryDto;
import com.chainfolio.dto.TokenBalanceDto;
import com.chainfolio.entity.PortfolioSnapshot;
import com.chainfolio.entity.TokenBalance;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PortfolioMapper {

    public PortfolioSnapshotDto toDto(PortfolioSnapshot snapshot, List<TokenBalance> tokenBalances) {
        return new PortfolioSnapshotDto(
                snapshot.getId(),
                snapshot.getWallet().getId(),
                snapshot.getWallet().getAddress(),
                snapshot.getEthBalance(),
                snapshot.getTotalUsd(),
                snapshot.getCreatedAt(),
                tokenBalances.stream().map(this::toDto).toList());
    }

    public TokenBalanceDto toDto(TokenBalance tokenBalance) {
        return new TokenBalanceDto(
                tokenBalance.getId(),
                tokenBalance.getSymbol(),
                tokenBalance.getContract(),
                tokenBalance.getBalance(),
                tokenBalance.getPriceUsd(),
                tokenBalance.getValueUsd());
    }

    public PortfolioResponse toResponse(PortfolioSnapshotDto snapshot) {
        return new PortfolioResponse(snapshot.walletAddress(), snapshot.ethBalance(), snapshot.tokenBalances());
    }

    public PortfolioSnapshotSummaryDto toSummaryDto(PortfolioSnapshot snapshot) {
        return new PortfolioSnapshotSummaryDto(
                snapshot.getId(), snapshot.getEthBalance(), snapshot.getTotalUsd(), snapshot.getCreatedAt());
    }

    public TokenBalance toEntity(TokenBalanceDto dto) {
        return TokenBalance.builder()
                .symbol(dto.symbol())
                .contract(dto.contract())
                .balance(dto.balance())
                .priceUsd(dto.priceUsd())
                .valueUsd(dto.valueUsd())
                .build();
    }
}
