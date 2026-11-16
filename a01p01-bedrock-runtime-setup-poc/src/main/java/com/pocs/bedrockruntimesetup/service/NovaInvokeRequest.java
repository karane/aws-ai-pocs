package com.pocs.bedrockruntimesetup.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record NovaInvokeRequest(
        @JsonProperty("schemaVersion") String schemaVersion,
        List<Message> messages,
        @JsonProperty("inferenceConfig") InferenceConfig inferenceConfig) {

    public record Message(String role, List<ContentPart> content) {
    }

    public record ContentPart(String text) {
    }

    public record InferenceConfig(@JsonProperty("maxTokens") int maxTokens) {
    }

    public static NovaInvokeRequest userPrompt(String prompt, int maxTokens) {
        return new NovaInvokeRequest(
                "messages-v1",
                List.of(new Message("user", List.of(new ContentPart(prompt)))),
                new InferenceConfig(maxTokens));
    }
}
