package com.chainfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.chainfolio.blockchain.BlockchainClient;
import com.chainfolio.blockchain.RawTokenBalance;
import com.chainfolio.dto.PortfolioResponse;
import com.chainfolio.dto.PortfolioSnapshotSummaryDto;
import com.chainfolio.pricing.PricingService;
import java.math.BigInteger;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Full stack: real controllers, services, mapper and Postgres (via Testcontainers). BlockchainClient
 * and PricingService are mocked — a permanent test suite shouldn't depend on live Alchemy/CoinGecko
 * network access. PricingService is left unstubbed deliberately: Mockito returns empty collections
 * (not null) by default for unstubbed Map/List-returning methods, which is exactly the "nothing
 * priced" case TokenService already handles gracefully.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Import(TestcontainersConfiguration.class)
class PortfolioIntegrationTest {

    private static final String WALLET = "0x" + "1".repeat(40);

    @Autowired private TestRestTemplate restTemplate;

    @MockitoBean private BlockchainClient blockchainClient;

    @MockitoBean private PricingService pricingService;

    @Test
    void refreshThenLookupThenHistoryFlowWorksEndToEnd() {
        given(blockchainClient.isValidAddress(WALLET)).willReturn(true);
        given(blockchainClient.getEthBalance(WALLET)).willReturn(BigInteger.valueOf(2_000_000_000_000_000_000L));
        given(blockchainClient.getTokenBalances(WALLET))
                .willReturn(List.of(new RawTokenBalance("0xcontract", "USDC", BigInteger.valueOf(5_000_000), 6)));

        ResponseEntity<PortfolioResponse> refreshResponse =
                restTemplate.postForEntity(
                        "/api/v1/portfolio/{wallet}/refresh", null, PortfolioResponse.class, WALLET);

        assertThat(refreshResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        PortfolioResponse refreshBody = refreshResponse.getBody();
        assertThat(refreshBody).isNotNull();
        assertThat(refreshBody.wallet()).isEqualTo(WALLET);
        assertThat(refreshBody.ethBalance()).isEqualByComparingTo("2");
        assertThat(refreshBody.tokens()).hasSize(1);
        assertThat(refreshBody.tokens().get(0).symbol()).isEqualTo("USDC");
        assertThat(refreshBody.tokens().get(0).balance()).isEqualByComparingTo("5");

        ResponseEntity<PortfolioResponse> lookupResponse =
                restTemplate.getForEntity("/api/v1/portfolio/{wallet}", PortfolioResponse.class, WALLET);

        assertThat(lookupResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(lookupResponse.getBody()).isNotNull();
        assertThat(lookupResponse.getBody().tokens()).hasSize(1);

        ResponseEntity<PortfolioSnapshotSummaryDto[]> historyResponse =
                restTemplate.getForEntity(
                        "/api/v1/portfolio/{wallet}/history", PortfolioSnapshotSummaryDto[].class, WALLET);

        assertThat(historyResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(historyResponse.getBody()).hasSize(1);
    }

    @Test
    void lookupReturns404BeforeAnyRefresh() {
        String unseenWallet = "0x" + "2".repeat(40);
        given(blockchainClient.isValidAddress(unseenWallet)).willReturn(true);

        ResponseEntity<String> response =
                restTemplate.getForEntity("/api/v1/portfolio/{wallet}", String.class, unseenWallet);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void invalidAddressReturns400BeforeAnyBlockchainCall() {
        given(blockchainClient.isValidAddress("not-an-address")).willReturn(false);

        ResponseEntity<String> response =
                restTemplate.getForEntity("/api/v1/portfolio/{wallet}", String.class, "not-an-address");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void recentWalletsIncludesWalletAfterRefresh() {
        String wallet = "0x" + "3".repeat(40);
        given(blockchainClient.isValidAddress(wallet)).willReturn(true);
        given(blockchainClient.getEthBalance(wallet)).willReturn(BigInteger.ZERO);
        given(blockchainClient.getTokenBalances(wallet)).willReturn(List.of());

        restTemplate.postForEntity("/api/v1/portfolio/{wallet}/refresh", null, PortfolioResponse.class, wallet);

        ResponseEntity<Object[]> walletsResponse = restTemplate.getForEntity("/api/v1/wallets", Object[].class);

        assertThat(walletsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(walletsResponse.getBody()).isNotEmpty();
    }
}
