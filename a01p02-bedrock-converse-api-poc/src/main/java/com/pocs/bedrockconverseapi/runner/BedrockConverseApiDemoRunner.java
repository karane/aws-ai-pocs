package com.pocs.bedrockconverseapi.runner;

import com.pocs.bedrockconverseapi.config.BedrockProperties;
import com.pocs.bedrockconverseapi.service.BedrockConverseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.TokenUsage;

@Component
public class BedrockConverseApiDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BedrockConverseApiDemoRunner.class);
    private static final String PREFIX = "[a01p02]";

    private final BedrockConverseService converseService;
    private final BedrockProperties properties;

    public BedrockConverseApiDemoRunner(BedrockConverseService converseService, BedrockProperties properties) {
        this.converseService = converseService;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live Converse call.", PREFIX);
            return;
        }

        log.info("{} Credentials resolved. Converse-ing with model '{}' in region '{}'...", PREFIX, properties.bedrock().modelId(), properties.region());

        try {
            ConverseResponse response = converseService.converse(
                    properties.bedrock().modelId(),
                    "You are a terse assistant. Answer in one short sentence.",
                    "Say hello and name the AWS service you are running on.");

            TokenUsage usage = response.usage();
            log.info("{} Model response: {}", PREFIX, converseService.firstReplyText(response));
            log.info("{} Usage: inputTokens={}, outputTokens={}, totalTokens={}",
                    PREFIX, usage.inputTokens(), usage.outputTokens(), usage.totalTokens());
        } catch (Exception e) {
            log.warn("{} Converse call failed ({}: {}). Check model access, model ID, and IAM permissions.",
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
