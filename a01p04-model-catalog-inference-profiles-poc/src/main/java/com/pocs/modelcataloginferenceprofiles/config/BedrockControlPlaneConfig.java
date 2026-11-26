package com.pocs.modelcataloginferenceprofiles.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrock.BedrockClient;

@Configuration
@EnableConfigurationProperties(BedrockCatalogProperties.class)
public class BedrockControlPlaneConfig {

    @Bean
    public BedrockClient bedrockClient(BedrockCatalogProperties properties) {
        return BedrockClient.builder()
                .region(Region.of(properties.region()))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }
}
