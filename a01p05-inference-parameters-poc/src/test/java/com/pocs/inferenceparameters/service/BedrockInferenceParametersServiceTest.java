package com.pocs.inferenceparameters.service;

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
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseOutput;
import software.amazon.awssdk.services.bedrockruntime.model.InferenceConfiguration;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

@ExtendWith(MockitoExtension.class)
class BedrockInferenceParametersServiceTest {

    @Mock
    private BedrockRuntimeClient bedrockRuntimeClient;

    @Test
    void converseWithDefaultsOmitsInferenceConfigAndAdditionalFields() {
        when(bedrockRuntimeClient.converse(any(ConverseRequest.class))).thenReturn(responseWithText("hi"));

        BedrockInferenceParametersService service = new BedrockInferenceParametersService(bedrockRuntimeClient);
        service.converseWithDefaults("some-model-id", "hello");

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient).converse(captor.capture());

        ConverseRequest sent = captor.getValue();
        assertThat(sent.modelId()).isEqualTo("some-model-id");
        assertThat(sent.inferenceConfig()).isNull();
        assertThat(sent.additionalModelRequestFields()).isNull();
    }

    @Test
    void converseWithParamsSendsInferenceConfigAndAdditionalFields() {
        when(bedrockRuntimeClient.converse(any(ConverseRequest.class))).thenReturn(responseWithText("hi"));

        BedrockInferenceParametersService service = new BedrockInferenceParametersService(bedrockRuntimeClient);
        InferenceConfiguration config = InferenceConfiguration.builder().temperature(0.0f).maxTokens(16).build();
        Document topK = service.anthropicTopK(5);

        service.converseWithParams("some-model-id", "hello", config, topK);

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient).converse(captor.capture());

        ConverseRequest sent = captor.getValue();
        assertThat(sent.inferenceConfig().temperature()).isEqualTo(0.0f);
        assertThat(sent.inferenceConfig().maxTokens()).isEqualTo(16);
        assertThat(sent.additionalModelRequestFields().asMap().get("top_k").asNumber().toString()).isEqualTo("5");
    }

    @Test
    void anthropicTopKBuildsNumericDocumentField() {
        BedrockInferenceParametersService service = new BedrockInferenceParametersService(bedrockRuntimeClient);

        Document document = service.anthropicTopK(42);

        assertThat(document.isMap()).isTrue();
        assertThat(document.asMap().get("top_k").asNumber().toString()).isEqualTo("42");
    }

    @Test
    void firstReplyTextExtractsTextFromFirstContentBlock() {
        BedrockInferenceParametersService service = new BedrockInferenceParametersService(bedrockRuntimeClient);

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
