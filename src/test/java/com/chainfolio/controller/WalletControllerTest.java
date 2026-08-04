package com.chainfolio.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.chainfolio.dto.WalletDto;
import com.chainfolio.service.WalletService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WalletController.class)
class WalletControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private WalletService walletService;

    @Test
    void getRecentWalletsReturnsListFromService() throws Exception {
        given(walletService.getRecentWallets())
                .willReturn(List.of(new WalletDto(UUID.randomUUID(), "0xabc", Instant.now())));

        mockMvc.perform(get("/api/v1/wallets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].address").value("0xabc"));
    }

    @Test
    void getRecentWalletsReturnsEmptyListWhenNoneExist() throws Exception {
        given(walletService.getRecentWallets()).willReturn(List.of());

        mockMvc.perform(get("/api/v1/wallets")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }
}
