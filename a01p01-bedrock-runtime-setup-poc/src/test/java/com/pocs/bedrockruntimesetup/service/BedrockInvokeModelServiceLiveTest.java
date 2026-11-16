package com.pocs.bedrockruntimesetup.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class BedrockInvokeModelServiceLiveTest {

    @Autowired
    private BedrockInvokeModelService invokeModelService;

    @Value("${aws.bedrock.model-id}")
    private String modelId;

    @Test
    void invokesNovaOnBedrockAndReceivesTextResponse() {
        NovaInvokeRequest request = NovaInvokeRequest.userPrompt(
                "Reply with exactly the word: pong", 50);

        NovaInvokeResponse response = invokeModelService.invoke(modelId, request);

        assertThat(response.firstText()).isNotBlank();
        assertThat(response.role()).isEqualTo("assistant");
    }
}
