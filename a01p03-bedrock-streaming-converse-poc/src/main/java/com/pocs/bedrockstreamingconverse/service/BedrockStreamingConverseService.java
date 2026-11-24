package com.pocs.bedrockstreamingconverse.service;

import java.util.List;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeAsyncClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlockDeltaEvent;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseStreamRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseStreamResponseHandler;
import software.amazon.awssdk.services.bedrockruntime.model.Message;
import software.amazon.awssdk.services.bedrockruntime.model.SystemContentBlock;

@Service
public class BedrockStreamingConverseService {

    private final BedrockRuntimeAsyncClient bedrockRuntimeAsyncClient;

    public BedrockStreamingConverseService(BedrockRuntimeAsyncClient bedrockRuntimeAsyncClient) {
        this.bedrockRuntimeAsyncClient = bedrockRuntimeAsyncClient;
    }

    public Flux<String> converseStream(String modelId, String systemPrompt, String userMessage) {
        Sinks.Many<String> sink = Sinks.many().unicast().onBackpressureBuffer();

        Message message = Message.builder()
                .role(ConversationRole.USER)
                .content(ContentBlock.fromText(userMessage))
                .build();

        ConverseStreamRequest.Builder requestBuilder = ConverseStreamRequest.builder()
                .modelId(modelId)
                .messages(List.of(message));

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            requestBuilder.system(SystemContentBlock.fromText(systemPrompt));
        }

        ConverseStreamResponseHandler handler = ConverseStreamResponseHandler.builder()
                .subscriber(ConverseStreamResponseHandler.Visitor.builder()
                        .onContentBlockDelta(event -> emitDeltaText(sink, event))
                        .build())
                .onError(sink::tryEmitError)
                .onComplete(sink::tryEmitComplete)
                .build();

        bedrockRuntimeAsyncClient.converseStream(requestBuilder.build(), handler)
                .whenComplete((response, throwable) -> {
                    if (throwable != null) {
                        sink.tryEmitError(throwable);
                    } else {
                        sink.tryEmitComplete();
                    }
                });

        return sink.asFlux();
    }

    private void emitDeltaText(Sinks.Many<String> sink, ContentBlockDeltaEvent event) {
        if (event.delta() != null && event.delta().text() != null) {
            sink.tryEmitNext(event.delta().text());
        }
    }
}
