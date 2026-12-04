package com.pocs.prompttemplate.runner;

import com.pocs.prompttemplate.config.BedrockProperties;
import com.pocs.prompttemplate.service.PromptTemplateService;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;

@Component
public class PromptTemplateDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PromptTemplateDemoRunner.class);
    private static final String PREFIX = "[a02p01]";

    private final PromptTemplateService promptTemplateService;
    private final BedrockProperties properties;

    public PromptTemplateDemoRunner(PromptTemplateService promptTemplateService, BedrockProperties properties) {
        this.promptTemplateService = promptTemplateService;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live Converse calls.", PREFIX);
            return;
        }

        String modelId = properties.bedrock().modelId();
        log.info("{} Credentials resolved. Rendering templates and calling Bedrock model '{}' in region '{}'...",
                PREFIX, modelId, properties.region());

        runAndLog("summarize", () -> promptTemplateService.converseWithTemplate(modelId, "summarize", Map.of(
                "sentence_count", "1",
                "tone", "neutral",
                "text", "Amazon Bedrock is a fully managed service that offers a choice of high-performing "
                        + "foundation models from leading AI companies through a single API, along with a broad "
                        + "set of capabilities to build generative AI applications."
        )));

        runAndLog("translate", () -> promptTemplateService.converseWithTemplate(modelId, "translate", Map.of(
                "source_language", "English",
                "target_language", "French",
                "text", "Externalized prompt templates make it easy to tune wording without redeploying code."
        )));
    }

    private void runAndLog(String templateKey, Supplier<ConverseResponse> call) {
        try {
            ConverseResponse response = call.get();
            log.info("{} Template '{}' reply: '{}'", PREFIX, templateKey, promptTemplateService.firstReplyText(response));
        } catch (Exception e) {
            log.warn("{} Template '{}' call failed ({}: {}).", PREFIX, templateKey, e.getClass().getSimpleName(), e.getMessage());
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
