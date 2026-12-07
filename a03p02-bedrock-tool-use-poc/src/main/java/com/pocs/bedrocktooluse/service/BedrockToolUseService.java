package com.pocs.bedrocktooluse.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;
import software.amazon.awssdk.services.bedrockruntime.model.StopReason;
import software.amazon.awssdk.services.bedrockruntime.model.ToolConfiguration;
import software.amazon.awssdk.services.bedrockruntime.model.ToolResultBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ToolResultContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ToolResultStatus;
import software.amazon.awssdk.services.bedrockruntime.model.ToolUseBlock;

@Service
public class BedrockToolUseService {

    private static final int MAX_TURNS = 5;

    private final BedrockRuntimeClient bedrockRuntimeClient;
    private final CalculatorTool calculatorTool;

    public BedrockToolUseService(BedrockRuntimeClient bedrockRuntimeClient, CalculatorTool calculatorTool) {
        this.bedrockRuntimeClient = bedrockRuntimeClient;
        this.calculatorTool = calculatorTool;
    }

    public String chat(String modelId, String userMessage) {
        List<Message> conversation = new ArrayList<>();
        conversation.add(Message.builder()
                .role(ConversationRole.USER)
                .content(ContentBlock.fromText(userMessage))
                .build());

        ToolConfiguration toolConfig = ToolConfiguration.builder()
                .tools(t -> t.toolSpec(calculatorTool.specification()))
                .build();

        for (int turn = 0; turn < MAX_TURNS; turn++) {
            ConverseRequest request = ConverseRequest.builder()
                    .modelId(modelId)
                    .messages(conversation)
                    .toolConfig(toolConfig)
                    .build();

            ConverseResponse response = bedrockRuntimeClient.converse(request);
            Message assistantMessage = response.output().message();
            conversation.add(assistantMessage);

            if (response.stopReason() != StopReason.TOOL_USE) {
                return assistantMessage.content().stream()
                        .map(ContentBlock::text)
                        .filter(text -> text != null)
                        .reduce("", (a, b) -> a + b);
            }

            List<ContentBlock> toolResults = new ArrayList<>();
            for (ContentBlock block : assistantMessage.content()) {
                ToolUseBlock toolUse = block.toolUse();
                if (toolUse == null) {
                    continue;
                }
                toolResults.add(executeTool(toolUse));
            }

            conversation.add(Message.builder()
                    .role(ConversationRole.USER)
                    .content(toolResults)
                    .build());
        }

        throw new IllegalStateException("Model kept requesting tool use past " + MAX_TURNS + " turns");
    }

    private ContentBlock executeTool(ToolUseBlock toolUse) {
        try {
            if (!CalculatorTool.NAME.equals(toolUse.name())) {
                throw new IllegalArgumentException("Unknown tool: " + toolUse.name());
            }

            double result = calculatorTool.execute(toolUse.input());

            return ContentBlock.fromToolResult(ToolResultBlock.builder()
                    .toolUseId(toolUse.toolUseId())
                    .content(ToolResultContentBlock.builder().text(String.valueOf(result)).build())
                    .status(ToolResultStatus.SUCCESS)
                    .build());
        } catch (Exception e) {
            return ContentBlock.fromToolResult(ToolResultBlock.builder()
                    .toolUseId(toolUse.toolUseId())
                    .content(ToolResultContentBlock.builder().text("Error: " + e.getMessage()).build())
                    .status(ToolResultStatus.ERROR)
                    .build());
        }
    }
}
