package com.pocs.bedrockstreamingconverse.runner;

import com.pocs.bedrockstreamingconverse.config.BedrockProperties;
import com.pocs.bedrockstreamingconverse.service.BedrockStreamingConverseService;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;

@Component
public class BedrockStreamingConverseDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BedrockStreamingConverseDemoRunner.class);
    private static final String PREFIX = "[a01p03]";

    private final BedrockStreamingConverseService streamingConverseService;
    private final BedrockProperties properties;

    public BedrockStreamingConverseDemoRunner(BedrockStreamingConverseService streamingConverseService, BedrockProperties properties) {
        this.streamingConverseService = streamingConverseService;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live ConverseStream call.", PREFIX);
            return;
        }

        log.info("{} Credentials resolved. Streaming Converse with model '{}' in region '{}'...", PREFIX, properties.bedrock().modelId(), properties.region());

        AtomicInteger chunkCount = new AtomicInteger();
        StringBuilder fullReply = new StringBuilder();

        try {
            streamingConverseService.converseStream(
                            properties.bedrock().modelId(),
                            "You are a terse assistant. Answer in one short sentence.",
                            "Say hello and name the AWS service you are running on.")
                    .doOnNext(chunk -> {
                        chunkCount.incrementAndGet();
                        fullReply.append(chunk);
                        log.info("{} Chunk #{}: '{}'", PREFIX, chunkCount.get(), chunk);
                    })
                    .doOnError(e -> log.warn("{} ConverseStream call failed ({}: {}). Check model access, model ID, and IAM permissions.",
                            PREFIX, e.getClass().getSimpleName(), e.getMessage()))
                    .doOnComplete(() -> log.info("{} Stream complete. {} chunk(s). Full reply: '{}'", PREFIX, chunkCount.get(), fullReply))
                    .onErrorResume(e -> Mono.empty())
                    .blockLast();
        } catch (Exception e) {
            log.warn("{} ConverseStream call failed ({}: {}). Check model access, model ID, and IAM permissions.",
                    PREFIX, e.getClass().getSimpleName(), e.getMessage());
        }
    }

    private boolean credentialsResolvable() {
        try (DefaultCredentialsProvider provider = DefaultCredentialsProvider.create()) {
            provider.resolveCredentials();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
