package com.xyz.carrentalservice.config;


import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
/**
 * Central configuration for external HTTP clients used by the service
 */
@Slf4j
@Configuration
public class ExternalApiConfig {

    @Value("${external.api.driving-license.url}")
    private String drivingLicenseBaseUrl;

    @Value("${external.api.car-rental-pricing.url}")
    private String carRentalPricingBaseUrl;

    @Value("${external.api.response-timeout-seconds:5}")
    private int responseTimeoutSeconds;

    /**
     * Creates a client for the Driving License API.
     *
     * The bean name is explicitly defined to allow unambiguous injection
     * when multiple generated API clients exist in the application context.
     * @return configured Driving License API client
     */
    @Bean("drivingLicenseApi")
    public com.xyz.carrentalservice.generated.license.api.DefaultApi drivingLicenseApi() {
        com.xyz.carrentalservice.generated.license.client.ApiClient apiClient =
                new com.xyz.carrentalservice.generated.license.client.ApiClient(
                        buildWebClient(drivingLicenseBaseUrl));
        apiClient.setBasePath(drivingLicenseBaseUrl);
        return new com.xyz.carrentalservice.generated.license.api.DefaultApi(apiClient);
    }

    /**
     * Creates a client for the Car Rental Pricing API.
     *
     * @return configured Car Rental Pricing API client
     */
    @Bean("carRentalPricingApi")
    public com.xyz.carrentalservice.generated.pricing.api.DefaultApi carRentalPricingApi() {
        com.xyz.carrentalservice.generated.pricing.client.ApiClient apiClient =
                new com.xyz.carrentalservice.generated.pricing.client.ApiClient(
                        buildWebClient(carRentalPricingBaseUrl));
        apiClient.setBasePath(carRentalPricingBaseUrl);
        return new com.xyz.carrentalservice.generated.pricing.api.DefaultApi(apiClient);
    }
    /**
     * Builds a WebClient instance with shared configuration applied.
     *
     * @param baseUrl base URL of the target external API
     * @return configured WebClient instance
     */
    
    private WebClient buildWebClient(String baseUrl) {
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(responseTimeoutSeconds));

        return WebClient.builder()
                .baseUrl(baseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(req -> {
            log.debug(">>> {} {}", req.method(), req.url());
            return Mono.just(req);
        });
    }

    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(res -> {
            log.debug("<<< {}", res.statusCode());
            return Mono.just(res);
        });
    }
}

