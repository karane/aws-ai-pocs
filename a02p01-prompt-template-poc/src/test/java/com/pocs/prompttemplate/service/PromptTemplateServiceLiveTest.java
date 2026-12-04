package com.pocs.prompttemplate.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class PromptTemplateServiceLiveTest {

    @Autowired
    private PromptTemplateService promptTemplateService;

    @Value("${aws.bedrock.model-id}")
    private String modelId;

    @Test
    void summarizeTemplateRendersAndGetsARealReply() {
        ConverseResponse response = promptTemplateService.converseWithTemplate(modelId, "summarize", Map.of(
                "sentence_count", "1",
                "tone", "neutral",
                "text", "Amazon Bedrock is a fully managed service offering foundation models from "
                        + "multiple providers through a single API."
        ));

        assertThat(promptTemplateService.firstReplyText(response)).isNotBlank();
    }

    @Test
    void translateTemplateRendersAndGetsARealReply() {
        ConverseResponse response = promptTemplateService.converseWithTemplate(modelId, "translate", Map.of(
                "source_language", "English",
                "target_language", "Spanish",
                "text", "Good morning"
        ));

        assertThat(promptTemplateService.firstReplyText(response)).isNotBlank();
    }
}
