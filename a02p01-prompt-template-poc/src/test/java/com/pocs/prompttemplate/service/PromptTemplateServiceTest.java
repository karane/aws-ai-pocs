package com.pocs.prompttemplate.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pocs.prompttemplate.prompt.PromptTemplateRegistry;
import java.util.Map;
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
class PromptTemplateServiceTest {

    @Mock
    private BedrockRuntimeClient bedrockRuntimeClient;

    private final PromptTemplateRegistry promptTemplateRegistry = new PromptTemplateRegistry();

    @Test
    void converseWithTemplateRendersTemplateAndSendsItAsTheUserMessage() {
        when(bedrockRuntimeClient.converse(any(ConverseRequest.class))).thenReturn(responseWithText("ok"));

        PromptTemplateService service = new PromptTemplateService(promptTemplateRegistry, bedrockRuntimeClient);
        service.converseWithTemplate("some-model-id", "translate", Map.of(
                "source_language", "English",
                "target_language", "German",
                "text", "hello"
        ));

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient).converse(captor.capture());

        ConverseRequest sent = captor.getValue();
        assertThat(sent.modelId()).isEqualTo("some-model-id");
        String sentText = sent.messages().get(0).content().get(0).text();
        assertThat(sentText).contains("English", "German", "hello");
        assertThat(sentText).doesNotContain("{source_language}");
    }

    @Test
    void firstReplyTextExtractsTextFromFirstContentBlock() {
        PromptTemplateService service = new PromptTemplateService(promptTemplateRegistry, bedrockRuntimeClient);

        ConverseResponse response = responseWithText("the reply");

        assertThat(service.firstReplyText(response)).isEqualTo("the reply");
    }

    private ConverseResponse responseWithText(String text) {
        Message message = Message.builder().content(ContentBlock.fromText(text)).build();
        return ConverseResponse.builder()
                .output(ConverseOutput.builder().message(message).build())
                .build();
    }
}
