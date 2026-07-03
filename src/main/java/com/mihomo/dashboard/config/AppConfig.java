package com.mihomo.dashboard.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Data
@Configuration
@ConfigurationProperties(prefix = "mihomo")
public class AppConfig {

    private ApiConfig api = new ApiConfig();

    @Data
    public static class ApiConfig {
        private String baseUrl = "http://127.0.0.1:9090";
        private int connectTimeout = 2000;
        private int readTimeout = 5000;
    }

    @Bean
    public RestTemplate mihomoRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Math.max(api.getConnectTimeout(), 500));
        factory.setReadTimeout(Math.max(api.getReadTimeout(), 1000));
        return new RestTemplateBuilder()
                .rootUri(api.getBaseUrl())
                .requestFactory(() -> factory)
                .build();
    }
}
