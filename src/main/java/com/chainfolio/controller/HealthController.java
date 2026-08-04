package com.chainfolio.controller;

import com.chainfolio.dto.HealthResponse;
import com.chainfolio.service.HealthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Health", description = "Liveness of Chainfolio's own dependencies")
public class HealthController {

    private final HealthService healthService;

    @GetMapping("/health")
    @Operation(
            summary = "Check Alchemy and database connectivity",
            description = "Always returns 200; inspect the alchemy/database fields for actual status.")
    public HealthResponse health() {
        return healthService.check();
    }
}
