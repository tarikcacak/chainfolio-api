package com.chainfolio.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.chainfolio.dto.HealthResponse;
import com.chainfolio.service.HealthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
class HealthControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private HealthService healthService;

    @Test
    void healthReturnsStatusFromService() throws Exception {
        given(healthService.check()).willReturn(new HealthResponse("UP", "UP", "12345"));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alchemy").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"))
                .andExpect(jsonPath("$.latestBlock").value("12345"));
    }

    @Test
    void healthReturns200EvenWhenDependenciesAreDown() throws Exception {
        given(healthService.check()).willReturn(new HealthResponse("DOWN", "DOWN", null));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alchemy").value("DOWN"))
                .andExpect(jsonPath("$.database").value("DOWN"));
    }
}
