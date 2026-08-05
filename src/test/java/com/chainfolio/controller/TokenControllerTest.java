package com.chainfolio.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.chainfolio.dto.TokenDetailsDto;
import com.chainfolio.exception.CoinGeckoException;
import com.chainfolio.exception.InvalidWalletAddressException;
import com.chainfolio.exception.TokenNotFoundException;
import com.chainfolio.service.TokenService;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TokenController.class)
class TokenControllerTest {

    private static final String CONTRACT = "0xA0b86991c6218b36c1d19D4a2e9Eb0cE3606eB48";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private TokenService tokenService;

    @Test
    void getTokenDetailsReturnsFullMarketData() throws Exception {
        given(tokenService.getTokenDetails(CONTRACT))
                .willReturn(
                        new TokenDetailsDto(
                                CONTRACT,
                                "usdc",
                                "USD Coin",
                                "https://example.com/usdc.png",
                                new BigDecimal("1.00"),
                                new BigDecimal("72000000000"),
                                5,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                Instant.now()));

        mockMvc.perform(get("/api/v1/tokens/{contract}", CONTRACT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contract").value(CONTRACT))
                .andExpect(jsonPath("$.name").value("USD Coin"))
                .andExpect(jsonPath("$.marketCapRank").value(5))
                .andExpect(jsonPath("$.priceUsd").value(1.00));
    }

    @Test
    void getTokenDetailsReturns404WhenNotListedOnCoinGecko() throws Exception {
        given(tokenService.getTokenDetails(CONTRACT))
                .willThrow(new TokenNotFoundException("No CoinGecko listing found for contract: " + CONTRACT));

        mockMvc.perform(get("/api/v1/tokens/{contract}", CONTRACT))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("TOKEN_NOT_FOUND"));
    }

    @Test
    void getTokenDetailsReturns400ForInvalidAddress() throws Exception {
        given(tokenService.getTokenDetails("bad")).willThrow(new InvalidWalletAddressException("Invalid address: bad"));

        mockMvc.perform(get("/api/v1/tokens/{contract}", "bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_ADDRESS"));
    }

    @Test
    void getTokenDetailsReturns502WhenCoinGeckoUnavailable() throws Exception {
        given(tokenService.getTokenDetails(CONTRACT))
                .willThrow(new CoinGeckoException("Failed to fetch CoinGecko market data for 1 ids", null));

        mockMvc.perform(get("/api/v1/tokens/{contract}", CONTRACT))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("COINGECKO_UNAVAILABLE"));
    }
}
