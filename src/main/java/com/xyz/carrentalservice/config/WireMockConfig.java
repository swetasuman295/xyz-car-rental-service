package com.xyz.carrentalservice.config;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Slf4j
@Configuration
@Profile("local")
public class WireMockConfig {

    private final WireMockServer wireMockServer;

    public WireMockConfig() {
        wireMockServer = new WireMockServer(
            WireMockConfiguration.wireMockConfig()
                .port(8089)
                .usingFilesUnderClasspath("wiremock")
        );
        wireMockServer.start();
        log.info("WireMock started on port 8089");
    }

    @PreDestroy
    public void stop() {
        wireMockServer.stop();
        log.info("WireMock stopped");
    }
}
