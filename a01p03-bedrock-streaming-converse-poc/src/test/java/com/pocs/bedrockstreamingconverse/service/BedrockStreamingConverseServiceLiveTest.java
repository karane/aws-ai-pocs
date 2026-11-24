package com.pocs.bedrockstreamingconverse.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.test.StepVerifier;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class BedrockStreamingConverseServiceLiveTest {

    @Autowired
    private BedrockStreamingConverseService streamingConverseService;

    @Value("${aws.bedrock.model-id}")
    private String modelId;

    @Test
    void streamsAtLeastOneChunkThenCompletes() {
        List<String> chunks = streamingConverseService
                .converseStream(modelId, "Be terse.", "Reply with exactly the word: pong")
                .collectList()
                .block(Duration.ofSeconds(30));

        assertThat(chunks).isNotEmpty();
        assertThat(String.join("", chunks)).isNotBlank();
    }

    @Test
    void completesWithoutErrorViaStepVerifier() {
        StepVerifier.create(streamingConverseService.converseStream(modelId, "Be terse.", "Say OK"))
                .thenConsumeWhile(chunk -> true)
                .verifyComplete();
    }
}
