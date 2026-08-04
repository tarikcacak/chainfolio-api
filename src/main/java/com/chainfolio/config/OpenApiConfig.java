package com.chainfolio.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI chainfolioOpenApi() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("Chainfolio API")
                                .description(
                                        "Tracks ERC-20 and ETH balances for any Ethereum wallet. Wallet portfolios"
                                                + " are captured as point-in-time snapshots via Alchemy; lookups"
                                                + " read the latest cached snapshot, refresh forces a new"
                                                + " on-chain sync.")
                                .version("v1")
                                .contact(new Contact().name("Chainfolio")));
    }
}
