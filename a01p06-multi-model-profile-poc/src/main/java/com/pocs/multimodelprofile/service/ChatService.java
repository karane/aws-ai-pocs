package com.pocs.multimodelprofile.service;

import com.pocs.multimodelprofile.config.BedrockProperties;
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
public class ChatService {

    private final BedrockRuntimeClient bedrockRuntimeClient;
    private final BedrockProperties properties;
    private final ModelRequestCustomizer modelRequestCustomizer;

    public ChatService(BedrockRuntimeClient bedrockRuntimeClient, BedrockProperties properties,
                        ModelRequestCustomizer modelRequestCustomizer) {
        this.bedrockRuntimeClient = bedrockRuntimeClient;
        this.properties = properties;
        this.modelRequestCustomizer = modelRequestCustomizer;
    }

    public String chat(String systemPrompt, String userMessage) {
        Message message = Message.builder()
                .role(ConversationRole.USER)
                .content(ContentBlock.fromText(userMessage))
                .build();

        ConverseRequest.Builder requestBuilder = ConverseRequest.builder()
                .modelId(properties.bedrock().modelId())
                .messages(List.of(message));

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            requestBuilder.system(SystemContentBlock.fromText(systemPrompt));
        }

        modelRequestCustomizer.customize(requestBuilder);

        ConverseResponse response = bedrockRuntimeClient.converse(requestBuilder.build());
        return response.output().message().content().stream()
                .findFirst()
                .map(ContentBlock::text)
                .orElse("");
    }

    public String activeProvider() {
        return properties.bedrock().provider();
    }

    public String activeModelId() {
        return properties.bedrock().modelId();
    }
}
