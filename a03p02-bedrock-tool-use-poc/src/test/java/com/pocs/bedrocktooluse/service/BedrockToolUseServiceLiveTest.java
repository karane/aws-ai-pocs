package com.pocs.bedrocktooluse.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class BedrockToolUseServiceLiveTest {

    @Autowired
    private BedrockToolUseService toolUseService;

    @Value("${aws.bedrock.model-id}")
    private String modelId;

    @Test
    void modelUsesCalculatorToolAndReturnsCorrectAnswer() {
        String reply = toolUseService.chat(modelId,
                "What is 123.5 multiplied by 42? Use the calculator tool, then state the final numeric answer.");

        assertThat(reply).isNotBlank();
        assertThat(reply).contains("5187");
    }
}
