package com.pocs.jsonmodestructuredoutput.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;
import software.amazon.awssdk.services.bedrockruntime.model.SystemContentBlock;

@Service
public class JsonStructuredOutputService {

    private static final String SCHEMA_DESCRIPTION = """
            You must respond with ONLY a single JSON object matching exactly this schema, \
            no prose, no markdown code fences, no explanation before or after it:
            {
              "title": string,
              "year": integer,
              "genre": string,
              "reason": string
            }""";

    private static final Pattern JSON_OBJECT_PATTERN = Pattern.compile("\\{.*}", Pattern.DOTALL);
    private static final int MAX_ATTEMPTS = 3;

    private final BedrockRuntimeClient bedrockRuntimeClient;
    private final ObjectMapper objectMapper;

    public JsonStructuredOutputService(BedrockRuntimeClient bedrockRuntimeClient, ObjectMapper objectMapper) {
        this.bedrockRuntimeClient = bedrockRuntimeClient;
        this.objectMapper = objectMapper;
    }

    public MovieRecommendation recommend(String modelId, String query) {
        String feedback = null;
        Exception lastFailure = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String rawText = invoke(modelId, query, feedback);
            try {
                return parse(rawText);
            } catch (Exception e) {
                lastFailure = e;
                feedback = "Your previous reply could not be parsed as the required JSON schema (error: "
                        + e.getMessage() + "). Reply again with ONLY the corrected JSON object, nothing else.";
            }
        }

        throw new StructuredOutputException(
                "Model failed to produce valid JSON matching the schema after " + MAX_ATTEMPTS + " attempts",
                lastFailure);
    }

    private String invoke(String modelId, String query, String retryFeedback) {
        Message.Builder userMessageBuilder = Message.builder().role(ConversationRole.USER);
        if (retryFeedback != null) {
            userMessageBuilder.content(ContentBlock.fromText(query + "\n\n" + retryFeedback));
        } else {
            userMessageBuilder.content(ContentBlock.fromText(query));
        }

        ConverseRequest request = ConverseRequest.builder()
                .modelId(modelId)
                .system(SystemContentBlock.fromText(SCHEMA_DESCRIPTION))
                .messages(List.of(userMessageBuilder.build()))
                .build();

        ConverseResponse response = bedrockRuntimeClient.converse(request);
        return response.output().message().content().stream()
                .findFirst()
                .map(ContentBlock::text)
                .orElse("");
    }

    MovieRecommendation parse(String rawText) throws Exception {
        String json = extractJsonObject(rawText);
        JsonNode node = objectMapper.readTree(json);
       
        if (!node.has("title") || !node.has("year") || !node.has("genre") || !node.has("reason")) {
            throw new IllegalArgumentException("Missing one or more required fields: title, year, genre, reason");
        }
       
        return objectMapper.treeToValue(node, MovieRecommendation.class);
    }

    private String extractJsonObject(String rawText) {
        Matcher matcher = JSON_OBJECT_PATTERN.matcher(rawText);
        if (matcher.find()) {
            return matcher.group();
        }
        return rawText;
    }
}
