package com.pocs.schemavalidationretry.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;
import software.amazon.awssdk.services.bedrockruntime.model.SystemContentBlock;

@Service
public class ReviewExtractionService {

    private static final String SCHEMA_DESCRIPTION = """
            You must respond with ONLY a single JSON object, no prose, no markdown fences, matching this schema:
            {
              "productName": string (max 100 chars),
              "rating": integer (1 to 5),
              "sentiment": one of "positive", "neutral", "negative",
              "summary": string (max 280 chars),
              "confidenceScore": number between 0.0 and 1.0, how confident you are in this extraction
            }""";

    private static final Pattern JSON_OBJECT_PATTERN = Pattern.compile("\\{.*}", Pattern.DOTALL);
    private static final int MAX_ATTEMPTS = 3;

    private final BedrockRuntimeClient bedrockRuntimeClient;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public ReviewExtractionService(BedrockRuntimeClient bedrockRuntimeClient, ObjectMapper objectMapper, Validator validator) {
        this.bedrockRuntimeClient = bedrockRuntimeClient;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    public ProductReview extract(String modelId, String reviewText) {
        String feedback = null;
        Exception lastFailure = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String rawText = invoke(modelId, reviewText, feedback);
            try {
                ProductReview review = parse(rawText);
                validate(review);
                return review;
            } catch (Exception e) {
                lastFailure = e;
                feedback = "Your previous reply was rejected (" + e.getMessage()
                        + "). Reply again with ONLY the corrected JSON object, nothing else.";
            }
        }

        throw new SchemaValidationException(
                "Model failed to produce a valid ProductReview after " + MAX_ATTEMPTS + " attempts", lastFailure);
    }

    private String invoke(String modelId, String reviewText, String retryFeedback) {
        String userText = "Extract structured data from this product review:\n\n" + reviewText
                + (retryFeedback != null ? "\n\n" + retryFeedback : "");

        ConverseRequest request = ConverseRequest.builder()
                .modelId(modelId)
                .system(SystemContentBlock.fromText(SCHEMA_DESCRIPTION))
                .messages(Message.builder().role(ConversationRole.USER).content(ContentBlock.fromText(userText)).build())
                .build();

        ConverseResponse response = bedrockRuntimeClient.converse(request);
        return response.output().message().content().stream()
                .findFirst()
                .map(ContentBlock::text)
                .orElse("");
    }

    ProductReview parse(String rawText) throws Exception {
        String json = extractJsonObject(rawText);
        return objectMapper.readValue(json, ProductReview.class);
    }

    void validate(ProductReview review) {
        Set<ConstraintViolation<ProductReview>> violations = validator.validate(review);
        if (!violations.isEmpty()) {
            String messages = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .collect(Collectors.joining("; "));
            throw new ConstraintViolationException(messages, violations);
        }
    }

    private String extractJsonObject(String rawText) {
        Matcher matcher = JSON_OBJECT_PATTERN.matcher(rawText);
        return matcher.find() ? matcher.group() : rawText;
    }
}
