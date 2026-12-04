package com.pocs.jsonmodestructuredoutput.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws")
public record BedrockProperties(String region, Bedrock bedrock) {

    public record Bedrock(String modelId) {
    }
}
