package com.pocs.bedrockstreamingconverse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.test.StepVerifier;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeAsyncClient;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseStreamRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseStreamResponseHandler;

@ExtendWith(MockitoExtension.class)
class BedrockStreamingConverseServiceTest {

    @Mock
    private BedrockRuntimeAsyncClient bedrockRuntimeAsyncClient;

    @Test
    void buildsConverseStreamRequestWithSystemPromptAndUserMessage() {
        when(bedrockRuntimeAsyncClient.converseStream(any(ConverseStreamRequest.class), any(ConverseStreamResponseHandler.class)))
                .thenAnswer(invocation -> {
                    ConverseStreamResponseHandler handler = invocation.getArgument(1);
                    handler.complete();
                    return CompletableFuture.completedFuture(null);
                });

        BedrockStreamingConverseService service = new BedrockStreamingConverseService(bedrockRuntimeAsyncClient);

        StepVerifier.create(service.converseStream("some-model-id", "Be terse.", "Hello"))
                .verifyComplete();

        ArgumentCaptor<ConverseStreamRequest> captor = ArgumentCaptor.forClass(ConverseStreamRequest.class);
        verify(bedrockRuntimeAsyncClient).converseStream(captor.capture(), any(ConverseStreamResponseHandler.class));

        ConverseStreamRequest sentRequest = captor.getValue();
        assertThat(sentRequest.modelId()).isEqualTo("some-model-id");
        assertThat(sentRequest.system().get(0).text()).isEqualTo("Be terse.");
        assertThat(sentRequest.messages().get(0).content().get(0).text()).isEqualTo("Hello");
    }

    @Test
    void omitsSystemBlockWhenSystemPromptIsBlank() {
        when(bedrockRuntimeAsyncClient.converseStream(any(ConverseStreamRequest.class), any(ConverseStreamResponseHandler.class)))
                .thenAnswer(invocation -> {
                    ConverseStreamResponseHandler handler = invocation.getArgument(1);
                    handler.complete();
                    return CompletableFuture.completedFuture(null);
                });

        BedrockStreamingConverseService service = new BedrockStreamingConverseService(bedrockRuntimeAsyncClient);

        StepVerifier.create(service.converseStream("some-model-id", "  ", "Hello"))
                .verifyComplete();

        ArgumentCaptor<ConverseStreamRequest> captor = ArgumentCaptor.forClass(ConverseStreamRequest.class);
        verify(bedrockRuntimeAsyncClient).converseStream(captor.capture(), any(ConverseStreamResponseHandler.class));

        assertThat(captor.getValue().system()).isEmpty();
    }

    @Test
    void propagatesErrorWhenUnderlyingCallFails() {
        RuntimeException failure = new RuntimeException("boom");

        when(bedrockRuntimeAsyncClient.converseStream(any(ConverseStreamRequest.class), any(ConverseStreamResponseHandler.class)))
                .thenReturn(CompletableFuture.failedFuture(failure));

        BedrockStreamingConverseService service = new BedrockStreamingConverseService(bedrockRuntimeAsyncClient);

        StepVerifier.create(service.converseStream("some-model-id", null, "Hello"))
                .expectErrorMatches(e -> e == failure)
                .verify();
    }

    @Test
    void propagatesErrorFromHandlerOnErrorCallback() {
        RuntimeException failure = new RuntimeException("stream error");

        when(bedrockRuntimeAsyncClient.converseStream(any(ConverseStreamRequest.class), any(ConverseStreamResponseHandler.class)))
                .thenAnswer(invocation -> {
                    ConverseStreamResponseHandler handler = invocation.getArgument(1);
                    handler.exceptionOccurred(failure);
                    return CompletableFuture.completedFuture(null);
                });

        BedrockStreamingConverseService service = new BedrockStreamingConverseService(bedrockRuntimeAsyncClient);

        StepVerifier.create(service.converseStream("some-model-id", null, "Hello"))
                .expectErrorMatches(e -> e == failure)
                .verify();
    }
}
