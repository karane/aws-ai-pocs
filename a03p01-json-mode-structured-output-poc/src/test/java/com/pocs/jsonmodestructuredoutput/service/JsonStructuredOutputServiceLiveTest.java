package com.pocs.jsonmodestructuredoutput.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class JsonStructuredOutputServiceLiveTest {

    @Autowired
    private JsonStructuredOutputService structuredOutputService;

    @Value("${aws.bedrock.model-id}")
    private String modelId;

    @Test
    void producesStructuredMovieRecommendationFromLiveModel() {
        MovieRecommendation recommendation = structuredOutputService.recommend(
                modelId, "Recommend one well-known science fiction movie.");

        assertThat(recommendation.title()).isNotBlank();
        assertThat(recommendation.year()).isPositive();
        assertThat(recommendation.genre()).isNotBlank();
        assertThat(recommendation.reason()).isNotBlank();
    }
}
