package com.pocs.prompttemplate.service;

import com.pocs.prompttemplate.prompt.PromptTemplateRegistry;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

@Service
public class PromptTemplateService {

    private final PromptTemplateRegistry promptTemplateRegistry;
    private final BedrockRuntimeClient bedrockRuntimeClient;

    public PromptTemplateService(PromptTemplateRegistry promptTemplateRegistry, BedrockRuntimeClient bedrockRuntimeClient) {
        this.promptTemplateRegistry = promptTemplateRegistry;
        this.bedrockRuntimeClient = bedrockRuntimeClient;
    }

    public ConverseResponse converseWithTemplate(String modelId, String templateKey, Map<String, ?> variables) {
        String renderedPrompt = promptTemplateRegistry.render(templateKey, variables);

        Message message = Message.builder()
                .role(ConversationRole.USER)
                .content(ContentBlock.fromText(renderedPrompt))
                .build();

    ConverseRequest request = ConverseRequest.builder()
                .modelId(modelId)
                .messages(List.of(message))
                .build();

        return bedrockRuntimeClient.converse(request);
    }

    public String firstReplyText(ConverseResponse response) {
        return response.output().message().content().stream()
                .findFirst()
                .map(ContentBlock::text)
                .orElse("");
    }
}
