package com.pocs.multimodelprofile.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pocs.multimodelprofile.config.BedrockProperties;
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
import software.amazon.awssdk.services.bedrockruntime.model.Message;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private BedrockRuntimeClient bedrockRuntimeClient;

    @Test
    void chatUsesModelIdFromPropertiesAndDelegatesCustomization() {
        BedrockProperties properties = new BedrockProperties("us-east-2", new BedrockProperties.Bedrock("claude", "configured-model-id"));

        when(bedrockRuntimeClient.converse(any(ConverseRequest.class))).thenReturn(responseWithText("hi"));

        ModelRequestCustomizer customizer = requestBuilder -> requestBuilder.additionalModelRequestFields(
                software.amazon.awssdk.core.document.Document.mapBuilder().putNumber("top_k", 7).build());

        ChatService chatService = new ChatService(bedrockRuntimeClient, properties, customizer);

        String reply = chatService.chat("Be terse.", "Hello");

        assertThat(reply).isEqualTo("hi");
        assertThat(chatService.activeProvider()).isEqualTo("claude");
        assertThat(chatService.activeModelId()).isEqualTo("configured-model-id");

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient).converse(captor.capture());

        ConverseRequest sent = captor.getValue();
        assertThat(sent.modelId()).isEqualTo("configured-model-id");
        assertThat(sent.system().get(0).text()).isEqualTo("Be terse.");
        assertThat(sent.additionalModelRequestFields().asMap().get("top_k").asNumber().toString()).isEqualTo("7");
    }

    @Test
    void chatOmitsSystemBlockWhenSystemPromptIsBlank() {
        BedrockProperties properties = new BedrockProperties("us-east-2", new BedrockProperties.Bedrock("nova", "configured-model-id"));

        when(bedrockRuntimeClient.converse(any(ConverseRequest.class))).thenReturn(responseWithText("hi"));

        ModelRequestCustomizer noOp = requestBuilder -> { };
        ChatService chatService = new ChatService(bedrockRuntimeClient, properties, noOp);

        chatService.chat("   ", "Hello");

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient).converse(captor.capture());
        assertThat(captor.getValue().system()).isEmpty();
    }

    private ConverseResponse responseWithText(String text) {
        Message message = Message.builder().content(ContentBlock.fromText(text)).build();
        return ConverseResponse.builder()
                .output(ConverseOutput.builder().message(message).build())
                .build();
    }
}
