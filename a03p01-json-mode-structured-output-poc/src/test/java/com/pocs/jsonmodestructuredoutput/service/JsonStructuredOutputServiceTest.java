package com.pocs.jsonmodestructuredoutput.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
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
class JsonStructuredOutputServiceTest {

    @Mock
    private BedrockRuntimeClient bedrockRuntimeClient;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void parsesCleanJsonObject() throws Exception {
        JsonStructuredOutputService service = new JsonStructuredOutputService(bedrockRuntimeClient, objectMapper);

        MovieRecommendation result = service.parse(
                "{\"title\":\"Arrival\",\"year\":2016,\"genre\":\"sci-fi\",\"reason\":\"first contact linguistics\"}");

        assertThat(result.title()).isEqualTo("Arrival");
        assertThat(result.year()).isEqualTo(2016);
        assertThat(result.genre()).isEqualTo("sci-fi");
    }

    @Test
    void extractsJsonObjectFromSurroundingProseOrMarkdownFences() throws Exception {
        JsonStructuredOutputService service = new JsonStructuredOutputService(bedrockRuntimeClient, objectMapper);

        MovieRecommendation result = service.parse(
                "Sure, here you go:\n```json\n{\"title\":\"Dune\",\"year\":2021,\"genre\":\"sci-fi\",\"reason\":\"epic scale\"}\n```");

        assertThat(result.title()).isEqualTo("Dune");
    }

    @Test
    void parseThrowsOnMissingRequiredField() {
        JsonStructuredOutputService service = new JsonStructuredOutputService(bedrockRuntimeClient, objectMapper);

        assertThatThrownBy(() -> service.parse("{\"title\":\"Dune\",\"year\":2021}"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void recommendRetriesAfterMalformedJsonAndSucceedsOnSecondAttempt() {
        ConverseResponse malformedResponse = textResponse("not json at all");
        ConverseResponse validResponse = textResponse(
                "{\"title\":\"Arrival\",\"year\":2016,\"genre\":\"sci-fi\",\"reason\":\"linguistics\"}");

        when(bedrockRuntimeClient.converse(any(ConverseRequest.class)))
                .thenReturn(malformedResponse)
                .thenReturn(validResponse);

        JsonStructuredOutputService service = new JsonStructuredOutputService(bedrockRuntimeClient, objectMapper);
        MovieRecommendation result = service.recommend("some-model-id", "Recommend a movie.");

        assertThat(result.title()).isEqualTo("Arrival");

        ArgumentCaptor<ConverseRequest> captor = ArgumentCaptor.forClass(ConverseRequest.class);
        verify(bedrockRuntimeClient, org.mockito.Mockito.times(2)).converse(captor.capture());
        assertThat(captor.getAllValues().get(1).messages().get(0).content().get(0).text())
                .contains("could not be parsed");
    }

    @Test
    void recommendThrowsAfterExhaustingRetries() {
        when(bedrockRuntimeClient.converse(any(ConverseRequest.class)))
                .thenReturn(textResponse("still not json"));

        JsonStructuredOutputService service = new JsonStructuredOutputService(bedrockRuntimeClient, objectMapper);

        assertThatThrownBy(() -> service.recommend("some-model-id", "Recommend a movie."))
                .isInstanceOf(StructuredOutputException.class);
    }

    private ConverseResponse textResponse(String text) {
        return ConverseResponse.builder()
                .output(ConverseOutput.builder()
                        .message(Message.builder()
                                .role(ConversationRole.ASSISTANT)
                                .content(ContentBlock.fromText(text))
                                .build())
                        .build())
                .build();
    }
}
