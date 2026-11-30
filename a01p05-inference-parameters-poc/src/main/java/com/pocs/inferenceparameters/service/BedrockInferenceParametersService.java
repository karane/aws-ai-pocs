package com.pocs.inferenceparameters.service;

import java.util.List;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.InferenceConfiguration;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

@Service
public class BedrockInferenceParametersService {

    private final BedrockRuntimeClient bedrockRuntimeClient;

    public BedrockInferenceParametersService(BedrockRuntimeClient bedrockRuntimeClient) {
        this.bedrockRuntimeClient = bedrockRuntimeClient;
    }

    public ConverseResponse converseWithDefaults(String modelId, String userMessage) {
        return bedrockRuntimeClient.converse(baseRequest(modelId, userMessage).build());
    }

    public ConverseResponse converseWithParams(String modelId, String userMessage,
                                                InferenceConfiguration inferenceConfiguration,
                                                Document additionalModelRequestFields) {
        ConverseRequest.Builder requestBuilder = baseRequest(modelId, userMessage);

        if (inferenceConfiguration != null) {
            requestBuilder.inferenceConfig(inferenceConfiguration);
        }
        if (additionalModelRequestFields != null) {
            requestBuilder.additionalModelRequestFields(additionalModelRequestFields);
        }

        return bedrockRuntimeClient.converse(requestBuilder.build());
    }

    public Document anthropicTopK(int topK) {
        return Document.mapBuilder()
                .putNumber("top_k", topK)
                .build();
    }

    public String firstReplyText(ConverseResponse response) {
        return response.output().message().content().stream()
                .findFirst()
                .map(ContentBlock::text)
                .orElse("");
    }

    private ConverseRequest.Builder baseRequest(String modelId, String userMessage) {
        Message message = Message.builder()
                .role(ConversationRole.USER)
                .content(ContentBlock.fromText(userMessage))
                .build();

        return ConverseRequest.builder()
                .modelId(modelId)
                .messages(List.of(message));
    }
}
