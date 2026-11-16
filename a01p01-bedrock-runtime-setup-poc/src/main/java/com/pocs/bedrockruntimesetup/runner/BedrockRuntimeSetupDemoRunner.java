package com.pocs.bedrockruntimesetup.runner;

import com.pocs.bedrockruntimesetup.config.BedrockProperties;
import com.pocs.bedrockruntimesetup.service.BedrockInvokeModelService;
import com.pocs.bedrockruntimesetup.service.NovaInvokeRequest;
import com.pocs.bedrockruntimesetup.service.NovaInvokeResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;

@Component
public class BedrockRuntimeSetupDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BedrockRuntimeSetupDemoRunner.class);
    private static final String PREFIX = "[a01p01]";

    private final BedrockInvokeModelService invokeModelService;
    private final BedrockProperties properties;

    public BedrockRuntimeSetupDemoRunner(BedrockInvokeModelService invokeModelService, BedrockProperties properties) {
        this.invokeModelService = invokeModelService;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live InvokeModel call.", PREFIX);
            return;
        }

        log.info("{} Credentials resolved. Invoking model '{}' in region '{}'...", PREFIX, properties.bedrock().modelId(), properties.region());

        try {
            NovaInvokeRequest request = NovaInvokeRequest.userPrompt(
                    "In one short sentence, say hello and name the AWS service you are running on.", 200);

            NovaInvokeResponse response = invokeModelService.invoke(properties.bedrock().modelId(), request);

            log.info("{} Model response: {}", PREFIX, response.firstText());
        } catch (Exception e) {
            log.warn("{} InvokeModel call failed ({}: {}). Check model access, model ID, and IAM permissions.",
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
