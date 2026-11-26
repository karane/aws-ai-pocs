package com.pocs.modelcataloginferenceprofiles.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws")
public record BedrockCatalogProperties(String region, Bedrock bedrock) {

    public record Bedrock(String modelIdFilter, String inferenceProfileId, String loggingLogGroupName, String loggingRoleArn) {
    }
}
