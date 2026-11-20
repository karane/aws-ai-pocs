package com.pocs.bedrockconverseapi.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class BedrockConverseServiceLiveTest {

    @Autowired
    private BedrockConverseService converseService;

    @Value("${aws.bedrock.model-id}")
    private String modelId;

    @Test
    void conversesWithBedrockAndReceivesTextResponse() {
        ConverseResponse response = converseService.converse(modelId, "Be terse.", "Reply with exactly the word: pong");

        assertThat(converseService.firstReplyText(response)).isNotBlank();
        assertThat(response.usage().totalTokens()).isPositive();
    }
}
