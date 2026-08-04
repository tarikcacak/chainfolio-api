package com.chainfolio.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.Web3jService;
import org.web3j.protocol.http.HttpService;

@Configuration
public class BlockchainConfig {

    @Bean
    public Web3jService web3jService(
            @Value("${alchemy.network}") String network, @Value("${alchemy.api-key}") String apiKey) {
        String url = "https://%s.g.alchemy.com/v2/%s".formatted(network, apiKey);
        return new HttpService(url);
    }

    @Bean(destroyMethod = "shutdown")
    public Web3j web3j(Web3jService web3jService) {
        return Web3j.build(web3jService);
    }

    @Bean
    public RestClient pricingRestClient(@Value("${alchemy.api-key}") String apiKey) {
        return RestClient.builder().baseUrl("https://api.g.alchemy.com/prices/v1/%s".formatted(apiKey)).build();
    }
}
