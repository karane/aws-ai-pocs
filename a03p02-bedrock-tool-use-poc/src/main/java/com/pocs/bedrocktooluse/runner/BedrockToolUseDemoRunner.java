package com.pocs.bedrocktooluse.runner;

import com.pocs.bedrocktooluse.config.BedrockProperties;
import com.pocs.bedrocktooluse.service.BedrockToolUseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;

@Component
public class BedrockToolUseDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BedrockToolUseDemoRunner.class);
    private static final String PREFIX = "[a03p02]";

    private final BedrockToolUseService toolUseService;
    private final BedrockProperties properties;

    public BedrockToolUseDemoRunner(BedrockToolUseService toolUseService, BedrockProperties properties) {
        this.toolUseService = toolUseService;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live tool-use call.", PREFIX);
            return;
        }

        log.info("{} Credentials resolved. Asking model '{}' in region '{}' a question that requires the calculator tool...",
                PREFIX, properties.bedrock().modelId(), properties.region());

        try {
            String reply = toolUseService.chat(properties.bedrock().modelId(),
                    "What is 123.5 multiplied by 42? Use the calculator tool, then state the final numeric answer.");

            log.info("{} Final model reply after tool round-trip: {}", PREFIX, reply);
        } catch (Exception e) {
            log.warn("{} Tool-use call failed ({}: {}). Check model access, model ID, and IAM permissions.",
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
