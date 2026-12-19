package com.etraining.reco.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Client HTTP vers le micro-service IA, avec timeouts stricts (aucun thread bloqué indéfiniment). */
@Configuration
public class AiClientConfig {

    @Bean
    public RestClient aiRestClient(@Value("${ai-service.url}") String baseUrl,
                                   @Value("${ai-service.timeout-ms}") int timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(timeoutMs);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }
}
