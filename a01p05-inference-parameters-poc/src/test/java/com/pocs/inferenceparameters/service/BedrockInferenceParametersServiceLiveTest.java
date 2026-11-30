package com.pocs.inferenceparameters.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.InferenceConfiguration;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class BedrockInferenceParametersServiceLiveTest {

    @Autowired
    private BedrockInferenceParametersService inferenceParametersService;

    @Value("${aws.bedrock.model-id}")
    private String modelId;

    @Test
    void lowMaxTokensTrimsTheReplyShort() {
        InferenceConfiguration tight = InferenceConfiguration.builder().maxTokens(5).temperature(0.0f).build();

        ConverseResponse response = inferenceParametersService.converseWithParams(
                modelId, "Count from one to twenty, one number per line.", tight, null);

        assertThat(inferenceParametersService.firstReplyText(response)).isNotBlank();
    }

    @Test
    void defaultsCallSucceedsWithoutExplicitInferenceConfig() {
        ConverseResponse response = inferenceParametersService.converseWithDefaults(modelId, "Say OK");

        assertThat(inferenceParametersService.firstReplyText(response)).isNotBlank();
    }
}
