package com.pocs.bedrockconverseapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

@ExtendWith(MockitoExtension.class)
class BedrockConverseServiceTest {

    @Mock
    private BedrockRuntimeClient bedrockRuntimeClient;

    @Test
    void buildsConverseRequestWithSystemPromptAndUserMessage() {
        ConverseResponse stubResponse = ConverseResponse.builder()
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromText("hi there"))
                                .build())
                        .build())
                .build();

        when(bedrockRuntimeClient.converse(any(ConverseRequest.class))).thenReturn(stubResponse);

        BedrockConverseService service = new BedrockConverseService(bedrockRuntimeClient);
        ConverseResponse response = service.converse("some-model-id", "Be terse.", "Hello");

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient).converse(captor.capture());

        ConverseRequest sentRequest = captor.getValue();
        assertThat(sentRequest.modelId()).isEqualTo("some-model-id");
        assertThat(sentRequest.system()).hasSize(1);
        assertThat(sentRequest.system().get(0).text()).isEqualTo("Be terse.");
        assertThat(sentRequest.messages()).hasSize(1);
        assertThat(sentRequest.messages().get(0).role()).isEqualTo(ConversationRole.USER);
        assertThat(sentRequest.messages().get(0).content().get(0).text()).isEqualTo("Hello");
        assertThat(response).isSameAs(stubResponse);
    }

    @Test
    void omitsSystemBlockWhenSystemPromptIsBlank() {
        ConverseResponse stubResponse = ConverseResponse.builder()
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromText("hi"))
                                .build())
                        .build())
                .build();

        when(bedrockRuntimeClient.converse(any(ConverseRequest.class))).thenReturn(stubResponse);

        BedrockConverseService service = new BedrockConverseService(bedrockRuntimeClient);
        service.converse("some-model-id", "  ", "Hello");

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient).converse(captor.capture());

        assertThat(captor.getValue().system()).isEmpty();
    }

    @Test
    void firstReplyTextExtractsTextFromFirstContentBlock() {
        ConverseResponse response = ConverseResponse.builder()
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromText("the reply"))
                                .build())
                        .build())
                .build();

        BedrockConverseService service = new BedrockConverseService(bedrockRuntimeClient);

        assertThat(service.firstReplyText(response)).isEqualTo("the reply");
    }
}
