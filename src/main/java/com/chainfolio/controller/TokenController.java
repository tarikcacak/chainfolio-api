package com.chainfolio.controller;

import com.chainfolio.dto.TokenDetailsDto;
import com.chainfolio.service.TokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tokens")
@RequiredArgsConstructor
@Tag(name = "Tokens", description = "Full token market data from CoinGecko, for a token details page")
public class TokenController {

    private final TokenService tokenService;

    @GetMapping("/{contract}")
    @Operation(
            summary = "Get full CoinGecko market data for a token",
            description =
                    "Fetched fresh from CoinGecko on every call — not cached or persisted. Returns 404 if the"
                            + " contract has no CoinGecko listing.")
    public TokenDetailsDto getTokenDetails(
            @Parameter(description = "ERC-20 contract address, 0x + 40 hex characters") @PathVariable
                    String contract) {
        return tokenService.getTokenDetails(contract);
    }
}
