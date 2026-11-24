package com.pocs.bedrockstreamingconverse.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeAsyncClient;

@Configuration
@EnableConfigurationProperties(BedrockProperties.class)
public class BedrockRuntimeConfig {

    @Bean
    public BedrockRuntimeAsyncClient bedrockRuntimeAsyncClient(BedrockProperties properties) {
        return BedrockRuntimeAsyncClient.builder()
                .region(Region.of(properties.region()))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }
}
