package com.pocs.schemavalidationretry.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class ReviewExtractionServiceLiveTest {

    @Autowired
    private ReviewExtractionService extractionService;

    @Value("${aws.bedrock.model-id}")
    private String modelId;

    @Test
    void extractsValidatedProductReviewFromLiveModel() {
        ProductReview review = extractionService.extract(modelId,
                "These wireless earbuds died after two weeks and the companion app never connected reliably. "
                        + "Returning them for a refund.");

        assertThat(review.productName()).isNotBlank();
        assertThat(review.rating()).isBetween(1, 5);
        assertThat(review.sentiment()).isIn("positive", "neutral", "negative");
        assertThat(review.summary()).isNotBlank();
        assertThat(review.confidenceScore()).isBetween(0.0, 1.0);
    }
}
