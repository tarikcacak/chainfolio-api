package com.chainfolio.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.chainfolio.dto.PortfolioSnapshotDto;
import com.chainfolio.dto.PortfolioSnapshotSummaryDto;
import com.chainfolio.dto.TokenBalanceDto;
import com.chainfolio.exception.InvalidWalletAddressException;
import com.chainfolio.exception.WalletNotFoundException;
import com.chainfolio.mapper.PortfolioMapper;
import com.chainfolio.service.PortfolioService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PortfolioController.class)
@Import(PortfolioMapper.class)
class PortfolioControllerTest {

    private static final String WALLET = "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private PortfolioService portfolioService;

    @Test
    void getPortfolioReturnsMappedResponse() throws Exception {
        given(portfolioService.getLatestSnapshot(WALLET)).willReturn(sampleSnapshotDto());

        mockMvc.perform(get("/api/v1/portfolio/{wallet}", WALLET))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wallet").value(WALLET))
                .andExpect(jsonPath("$.ethBalance").value(1.5))
                .andExpect(jsonPath("$.tokens", hasSize(1)))
                .andExpect(jsonPath("$.tokens[0].symbol").value("USDC"));
    }

    @Test
    void getPortfolioReturns404WhenWalletHasNoSnapshotYet() throws Exception {
        given(portfolioService.getLatestSnapshot(WALLET))
                .willThrow(new WalletNotFoundException("No portfolio data yet for wallet " + WALLET));

        mockMvc.perform(get("/api/v1/portfolio/{wallet}", WALLET))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("WALLET_NOT_FOUND"));
    }

    @Test
    void getPortfolioReturns400ForInvalidAddress() throws Exception {
        given(portfolioService.getLatestSnapshot("bad"))
                .willThrow(new InvalidWalletAddressException("Invalid wallet address: bad"));

        mockMvc.perform(get("/api/v1/portfolio/{wallet}", "bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_ADDRESS"));
    }

    @Test
    void getHistoryReturnsSnapshotSummaryList() throws Exception {
        given(portfolioService.getHistory(WALLET))
                .willReturn(
                        List.of(
                                new PortfolioSnapshotSummaryDto(
                                        UUID.randomUUID(), BigDecimal.ONE, null, Instant.now())));

        mockMvc.perform(get("/api/v1/portfolio/{wallet}/history", WALLET))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void refreshCallsCaptureSnapshotAndReturnsMappedResponse() throws Exception {
        given(portfolioService.captureSnapshot(WALLET)).willReturn(sampleSnapshotDto());

        mockMvc.perform(post("/api/v1/portfolio/{wallet}/refresh", WALLET))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wallet").value(WALLET));

        verify(portfolioService).captureSnapshot(WALLET);
    }

    private PortfolioSnapshotDto sampleSnapshotDto() {
        return new PortfolioSnapshotDto(
                UUID.randomUUID(),
                UUID.randomUUID(),
                WALLET,
                new BigDecimal("1.5"),
                null,
                Instant.now(),
                List.of(
                        new TokenBalanceDto(
                                UUID.randomUUID(),
                                "USDC",
                                null,
                                "0xcontract",
                                new BigDecimal("100"),
                                null,
                                null,
                                null)));
    }
}
