package com.chainfolio.controller;

import com.chainfolio.dto.PortfolioResponse;
import com.chainfolio.dto.PortfolioSnapshotSummaryDto;
import com.chainfolio.mapper.PortfolioMapper;
import com.chainfolio.service.PortfolioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/portfolio")
@RequiredArgsConstructor
@Tag(name = "Portfolio", description = "Wallet balance lookups, history, and on-demand blockchain sync")
public class PortfolioController {

    private final PortfolioService portfolioService;
    private final PortfolioMapper portfolioMapper;

    @GetMapping("/{wallet}")
    @Operation(
            summary = "Get the latest cached portfolio for a wallet",
            description =
                    "Reads the most recent snapshot from the database — does not touch the blockchain. Returns"
                            + " 404 if the wallet has never been refreshed.")
    public PortfolioResponse getPortfolio(
            @Parameter(description = "Ethereum address, 0x + 40 hex characters") @PathVariable String wallet) {
        return portfolioMapper.toResponse(portfolioService.getLatestSnapshot(wallet));
    }

    @GetMapping("/{wallet}/history")
    @Operation(
            summary = "Get all past snapshots for a wallet",
            description = "Ordered newest first. Each entry is a lightweight summary (no token breakdown).")
    public List<PortfolioSnapshotSummaryDto> getHistory(
            @Parameter(description = "Ethereum address, 0x + 40 hex characters") @PathVariable String wallet) {
        return portfolioService.getHistory(wallet);
    }

    @PostMapping("/{wallet}/refresh")
    @Operation(
            summary = "Force a new blockchain sync for a wallet",
            description =
                    "Fetches live ETH and token balances from Alchemy and persists a new snapshot. This is the"
                            + " only endpoint that calls the blockchain.")
    public PortfolioResponse refresh(
            @Parameter(description = "Ethereum address, 0x + 40 hex characters") @PathVariable String wallet) {
        return portfolioMapper.toResponse(portfolioService.captureSnapshot(wallet));
    }
}
