package com.chainfolio.service;

import com.chainfolio.dto.WalletDto;
import com.chainfolio.repository.WalletRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;

    public List<WalletDto> getRecentWallets() {
        return walletRepository.findTop20ByOrderByCreatedAtDesc().stream()
                .map(wallet -> new WalletDto(wallet.getId(), wallet.getAddress(), wallet.getCreatedAt()))
                .toList();
    }
}
