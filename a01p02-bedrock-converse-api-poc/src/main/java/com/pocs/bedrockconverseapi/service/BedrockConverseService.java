package com.pocs.bedrockconverseapi.service;

import java.util.List;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;
import software.amazon.awssdk.services.bedrockruntime.model.SystemContentBlock;

@Service
public class BedrockConverseService {

    private final BedrockRuntimeClient bedrockRuntimeClient;

    public BedrockConverseService(BedrockRuntimeClient bedrockRuntimeClient) {
        this.bedrockRuntimeClient = bedrockRuntimeClient;
    }

    public ConverseResponse converse(String modelId, String systemPrompt, String userMessage) {
        Message message = Message.builder()
                .role(ConversationRole.USER)
                .content(ContentBlock.fromText(userMessage))
                .build();

        ConverseRequest.Builder requestBuilder = ConverseRequest.builder()
                .modelId(modelId)
                .messages(List.of(message));

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            requestBuilder.system(SystemContentBlock.fromText(systemPrompt));
        }

        return bedrockRuntimeClient.converse(requestBuilder.build());
    }

    public String firstReplyText(ConverseResponse response) {
        return response.output().message().content().stream()
                .findFirst()
                .map(ContentBlock::text)
                .orElse("");
    }
}
