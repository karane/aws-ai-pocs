package com.pocs.bedrocktooluse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseOutput;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.Message;
import software.amazon.awssdk.services.bedrockruntime.model.StopReason;
import software.amazon.awssdk.services.bedrockruntime.model.ToolUseBlock;

@ExtendWith(MockitoExtension.class)
class BedrockToolUseServiceTest {

    @Mock
    private BedrockRuntimeClient bedrockRuntimeClient;

    @Test
    void executesToolAndReturnsFinalReplyAfterRoundTrip() {
        Document toolInput = Document.mapBuilder()
                .putString("operation", "multiply")
                .putNumber("a", 123.5)
                .putNumber("b", 42)
                .build();

        ConverseResponse toolUseResponse = ConverseResponse.builder()
                .stopReason(StopReason.TOOL_USE)
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromToolUse(ToolUseBlock.builder()
                                        .toolUseId("tool-1")
                                        .name(CalculatorTool.NAME)
                                        .input(toolInput)
                                        .build()))
                                .build())
                        .build())
                .build();

        ConverseResponse finalResponse = ConverseResponse.builder()
                .stopReason(StopReason.END_TURN)
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromText("The answer is 5187.0"))
                                .build())
                        .build())
                .build();

        when(bedrockRuntimeClient.converse(any(ConverseRequest.class)))
                .thenReturn(toolUseResponse)
                .thenReturn(finalResponse);

        BedrockToolUseService service = new BedrockToolUseService(bedrockRuntimeClient, new CalculatorTool());
        String reply = service.chat("some-model-id", "What is 123.5 times 42?");

        assertThat(reply).isEqualTo("The answer is 5187.0");

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient, org.mockito.Mockito.times(2)).converse(captor.capture());

        ConverseRequest secondRequest = captor.getAllValues().get(1);
        assertThat(secondRequest.messages()).hasSize(3);
        ContentBlock toolResultBlock = secondRequest.messages().get(2).content().get(0);
        assertThat(toolResultBlock.toolResult().toolUseId()).isEqualTo("tool-1");
        assertThat(toolResultBlock.toolResult().content().get(0).text()).isEqualTo("5187.0");
    }

    @Test
    void returnsImmediatelyWhenModelDoesNotRequestATool() {
        ConverseResponse response = ConverseResponse.builder()
                .stopReason(StopReason.END_TURN)
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromText("hello"))
                                .build())
                        .build())
                .build();

        when(bedrockRuntimeClient.converse(any(ConverseRequest.class))).thenReturn(response);

        BedrockToolUseService service = new BedrockToolUseService(bedrockRuntimeClient, new CalculatorTool());
        String reply = service.chat("some-model-id", "hi");

        assertThat(reply).isEqualTo("hello");
        verify(bedrockRuntimeClient, org.mockito.Mockito.times(1)).converse(any(ConverseRequest.class));
    }
}
