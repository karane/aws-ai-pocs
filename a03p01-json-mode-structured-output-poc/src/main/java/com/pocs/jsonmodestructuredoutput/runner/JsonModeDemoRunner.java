package com.pocs.jsonmodestructuredoutput.runner;

import com.pocs.jsonmodestructuredoutput.config.BedrockProperties;
import com.pocs.jsonmodestructuredoutput.service.JsonStructuredOutputService;
import com.pocs.jsonmodestructuredoutput.service.MovieRecommendation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;

@Component
public class JsonModeDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(JsonModeDemoRunner.class);
    private static final String PREFIX = "[a03p01]";

    private final JsonStructuredOutputService structuredOutputService;
    private final BedrockProperties properties;

    public JsonModeDemoRunner(JsonStructuredOutputService structuredOutputService, BedrockProperties properties) {
        this.structuredOutputService = structuredOutputService;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live JSON-mode call.", PREFIX);
            return;
        }

        log.info("{} Credentials resolved. Requesting structured JSON from model '{}' in region '{}'...",
                PREFIX, properties.bedrock().modelId(), properties.region());

        try {
            MovieRecommendation recommendation = structuredOutputService.recommend(
                    properties.bedrock().modelId(),
                    "Recommend one well-known science fiction movie.");

            log.info("{} Parsed structured output: title='{}', year={}, genre='{}', reason='{}'",
                    PREFIX, recommendation.title(), recommendation.year(), recommendation.genre(), recommendation.reason());
        } catch (Exception e) {
            log.warn("{} Structured output call failed ({}: {}). Check model access, model ID, and IAM permissions.",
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
