package com.chainfolio.mapper;

import com.chainfolio.dto.PortfolioResponse;
import com.chainfolio.dto.PortfolioSnapshotDto;
import com.chainfolio.dto.PortfolioSnapshotSummaryDto;
import com.chainfolio.dto.TokenBalanceDto;
import com.chainfolio.entity.PortfolioSnapshot;
import com.chainfolio.entity.TokenBalance;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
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

    /**
     * Same as {@link #toDto(PortfolioSnapshot, List)} but takes already-built DTOs directly,
     * bypassing the entity round-trip. Needed right after a fresh capture: the persisted
     * TokenBalance entities don't carry name/iconUrl (those aren't stored — see
     * {@link #mergeWithEnrichment}), so the response has to be built from the enriched DTOs
     * instead of re-deriving from what was just saved.
     */
    public PortfolioSnapshotDto toSnapshotDto(PortfolioSnapshot snapshot, List<TokenBalanceDto> tokenBalances) {
        return new PortfolioSnapshotDto(
                snapshot.getId(),
                snapshot.getWallet().getId(),
                snapshot.getWallet().getAddress(),
                snapshot.getEthBalance(),
                snapshot.getTotalUsd(),
                snapshot.getCreatedAt(),
                tokenBalances);
    }

    public TokenBalanceDto toDto(TokenBalance tokenBalance) {
        return new TokenBalanceDto(
                tokenBalance.getId(),
                tokenBalance.getSymbol(),
                null,
                tokenBalance.getContract(),
                tokenBalance.getBalance(),
                tokenBalance.getPriceUsd(),
                tokenBalance.getValueUsd(),
                null);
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

    /**
     * Rebuilds the DTO list for a just-persisted snapshot: takes the generated id from each
     * persisted entity, and the name/iconUrl (never persisted) back from the pre-save DTOs,
     * matched by contract address.
     */
    public List<TokenBalanceDto> mergeWithEnrichment(List<TokenBalance> persisted, List<TokenBalanceDto> enriched) {
        Map<String, TokenBalanceDto> enrichedByContract =
                enriched.stream()
                        .collect(Collectors.toMap(dto -> dto.contract().toLowerCase(), Function.identity(), (a, b) -> a));

        return persisted.stream().map(entity -> mergeOne(entity, enrichedByContract)).toList();
    }

    private TokenBalanceDto mergeOne(TokenBalance entity, Map<String, TokenBalanceDto> enrichedByContract) {
        TokenBalanceDto match = enrichedByContract.get(entity.getContract().toLowerCase());
        return new TokenBalanceDto(
                entity.getId(),
                entity.getSymbol(),
                match == null ? null : match.name(),
                entity.getContract(),
                entity.getBalance(),
                entity.getPriceUsd(),
                entity.getValueUsd(),
                match == null ? null : match.iconUrl());
    }
}
