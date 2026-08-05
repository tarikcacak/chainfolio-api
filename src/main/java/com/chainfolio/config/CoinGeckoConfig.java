package com.chainfolio.config;

import com.chainfolio.pricing.CoinGeckoProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(CoinGeckoProperties.class)
public class CoinGeckoConfig {

    @Bean
    public RestClient coinGeckoRestClient(CoinGeckoProperties properties) {
        return RestClient.builder()
                .baseUrl("https://api.coingecko.com/api/v3")
                .defaultHeader("x-cg-demo-api-key", properties.apiKey())
                .build();
    }
}
