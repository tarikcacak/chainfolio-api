package com.chainfolio.dto;

import java.time.Instant;
import java.util.UUID;

public record WalletDto(UUID id, String address, Instant createdAt) {}
