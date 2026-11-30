package com.pocs.inferenceparameters.runner;

import com.pocs.inferenceparameters.config.BedrockProperties;
import com.pocs.inferenceparameters.service.BedrockInferenceParametersService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.InferenceConfiguration;

@Component
public class InferenceParametersDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InferenceParametersDemoRunner.class);
    private static final String PREFIX = "[a01p05]";
    private static final String PROMPT = "List three colors, one word each, separated by commas.";

    private final BedrockInferenceParametersService inferenceParametersService;
    private final BedrockProperties properties;

    public InferenceParametersDemoRunner(BedrockInferenceParametersService inferenceParametersService, BedrockProperties properties) {
        this.inferenceParametersService = inferenceParametersService;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live Converse calls.", PREFIX);
            return;
        }

        String modelId = properties.bedrock().modelId();
        log.info("{} Credentials resolved. Comparing inference parameters on model '{}' in region '{}'...", PREFIX, modelId, properties.region());

        runAndLog("Defaults (no InferenceConfiguration)", () -> inferenceParametersService.converseWithDefaults(modelId, PROMPT));

        InferenceConfiguration deterministic = InferenceConfiguration.builder()
                .temperature(0.0f)
                .topP(0.1f)
                .maxTokens(32)
                .stopSequences("STOP")
                .build();
        runAndLog("Deterministic (temperature=0.0, topP=0.1, maxTokens=32)",
                () -> inferenceParametersService.converseWithParams(modelId, PROMPT, deterministic, null));

        InferenceConfiguration creative = InferenceConfiguration.builder()
                .temperature(1.0f)
                .maxTokens(32)
                .build();
        runAndLog("Creative + Anthropic-specific additionalModelRequestFields top_k=250 (only meaningful on an Anthropic model; may be rejected by others)",
                () -> inferenceParametersService.converseWithParams(modelId, PROMPT, creative, inferenceParametersService.anthropicTopK(250)));
    }

    private void runAndLog(String label, java.util.function.Supplier<ConverseResponse> call) {
        try {
            ConverseResponse response = call.get();
            log.info("{} {}: '{}'", PREFIX, label, inferenceParametersService.firstReplyText(response));
        } catch (Exception e) {
            log.warn("{} {} failed ({}: {}).", PREFIX, label, e.getClass().getSimpleName(), e.getMessage());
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
