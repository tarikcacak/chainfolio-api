package com.chainfolio.controller;

import com.chainfolio.dto.WalletDto;
import com.chainfolio.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
@Tag(name = "Wallets", description = "Known wallets")
public class WalletController {

    private final WalletService walletService;

    @GetMapping
    @Operation(summary = "List the 20 most recently seen wallets", description = "Ordered newest first.")
    public List<WalletDto> getRecentWallets() {
        return walletService.getRecentWallets();
    }
}
