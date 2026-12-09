package com.pocs.schemavalidationretry.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseOutput;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

@ExtendWith(MockitoExtension.class)
class ReviewExtractionServiceTest {

    @Mock
    private BedrockRuntimeClient bedrockRuntimeClient;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void parsesValidReview() throws Exception {
        ReviewExtractionService service = new ReviewExtractionService(bedrockRuntimeClient, objectMapper, validator);

        ProductReview review = service.parse("""
                {"productName":"Wireless Earbuds","rating":1,"sentiment":"negative",
                 "summary":"Died after two weeks","confidenceScore":0.9}""");

        assertThat(review.productName()).isEqualTo("Wireless Earbuds");
        assertThat(review.rating()).isEqualTo(1);
    }

    @Test
    void validateThrowsConstraintViolationExceptionForOutOfRangeRating() {
        ReviewExtractionService service = new ReviewExtractionService(bedrockRuntimeClient, objectMapper, validator);
        ProductReview invalidRating = new ProductReview("Earbuds", 7, "negative", "Broke", 0.9);

        assertThatThrownBy(() -> service.validate(invalidRating))
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("rating");
    }

    @Test
    void validateThrowsConstraintViolationExceptionForInvalidSentimentEnum() {
        ReviewExtractionService service = new ReviewExtractionService(bedrockRuntimeClient, objectMapper, validator);
        ProductReview invalidSentiment = new ProductReview("Earbuds", 3, "meh", "Broke", 0.9);

        assertThatThrownBy(() -> service.validate(invalidSentiment))
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("sentiment");
    }

    @Test
    void validateThrowsConstraintViolationExceptionForOutOfRangeConfidenceScore() {
        ReviewExtractionService service = new ReviewExtractionService(bedrockRuntimeClient, objectMapper, validator);
        ProductReview invalidConfidence = new ProductReview("Earbuds", 3, "negative", "Broke", 1.5);

        assertThatThrownBy(() -> service.validate(invalidConfidence))
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("confidenceScore");
    }

    @Test
    void extractRetriesAfterConstraintViolationAndSucceedsOnSecondAttempt() {
        ConverseResponse invalidRatingResponse = textResponse(
                "{\"productName\":\"Earbuds\",\"rating\":9,\"sentiment\":\"negative\",\"summary\":\"Broke\",\"confidenceScore\":0.9}");
        ConverseResponse validResponse = textResponse(
                "{\"productName\":\"Earbuds\",\"rating\":1,\"sentiment\":\"negative\",\"summary\":\"Broke\",\"confidenceScore\":0.9}");

        when(bedrockRuntimeClient.converse(any(ConverseRequest.class)))
                .thenReturn(invalidRatingResponse)
                .thenReturn(validResponse);

        ReviewExtractionService service = new ReviewExtractionService(bedrockRuntimeClient, objectMapper, validator);
        ProductReview review = service.extract("some-model-id", "Terrible earbuds.");

        assertThat(review.rating()).isEqualTo(1);

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient, org.mockito.Mockito.times(2)).converse(captor.capture());
        assertThat(captor.getAllValues().get(1).messages().get(0).content().get(0).text())
                .contains("rating");
    }

    @Test
    void extractThrowsAfterExhaustingRetries() {
        when(bedrockRuntimeClient.converse(any(ConverseRequest.class)))
                .thenReturn(textResponse(
                        "{\"productName\":\"Earbuds\",\"rating\":9,\"sentiment\":\"negative\",\"summary\":\"Broke\",\"confidenceScore\":0.9}"));

        ReviewExtractionService service = new ReviewExtractionService(bedrockRuntimeClient, objectMapper, validator);

        assertThatThrownBy(() -> service.extract("some-model-id", "Terrible earbuds."))
                .isInstanceOf(SchemaValidationException.class);
    }

    private ConverseResponse textResponse(String text) {
        return ConverseResponse.builder()
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromText(text))
                                .build())
                        .build())
                .build();
    }
}
