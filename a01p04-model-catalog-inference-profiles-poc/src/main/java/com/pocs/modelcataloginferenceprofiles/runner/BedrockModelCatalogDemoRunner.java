package com.pocs.modelcataloginferenceprofiles.runner;

import com.pocs.modelcataloginferenceprofiles.config.BedrockCatalogProperties;
import com.pocs.modelcataloginferenceprofiles.service.BedrockModelCatalogService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.services.bedrock.model.FoundationModelSummary;
import software.amazon.awssdk.services.bedrock.model.InferenceProfileSummary;

@Component
public class BedrockModelCatalogDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BedrockModelCatalogDemoRunner.class);
    private static final String PREFIX = "[a01p04]";

    private final BedrockModelCatalogService catalogService;
    private final BedrockCatalogProperties properties;

    public BedrockModelCatalogDemoRunner(BedrockModelCatalogService catalogService, BedrockCatalogProperties properties) {
        this.catalogService = catalogService;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live Bedrock catalog calls.", PREFIX);
            return;
        }

        log.info("{} Credentials resolved. Inspecting Bedrock model catalog in region '{}'...", PREFIX, properties.region());

        try {
            logFoundationModels();
            logInferenceProfiles();
        } catch (Exception e) {
            log.warn("{} Bedrock control-plane call failed ({}: {}). Check IAM permissions (bedrock:ListFoundationModels/ListInferenceProfiles/GetInferenceProfile).",
                    PREFIX, e.getClass().getSimpleName(), e.getMessage());
        }
    }

    private void logFoundationModels() {
        List<FoundationModelSummary> models = catalogService.listFoundationModels();
        String filter = properties.bedrock().modelIdFilter();

        long matching = models.stream()
                .filter(m -> filter == null || filter.isBlank() || m.modelId().contains(filter))
                .count();
        log.info("{} Found {} foundation model(s) total, {} matching filter '{}'.", PREFIX, models.size(), matching, filter);

        models.stream()
                .filter(m -> filter == null || filter.isBlank() || m.modelId().contains(filter))
                .forEach(m -> log.info("{}   {} [{}] on-demand={} provisioned-throughput={} streaming={}",
                        PREFIX, m.modelId(), m.providerName(),
                        catalogService.supportsOnDemand(m), catalogService.supportsProvisionedThroughput(m),
                        m.responseStreamingSupported()));
    }

    private void logInferenceProfiles() {
        List<InferenceProfileSummary> profiles = catalogService.listInferenceProfiles();
        log.info("{} Found {} inference profile(s).", PREFIX, profiles.size());

        profiles.forEach(p -> log.info("{}   {} ({}) type={} status={} models={}",
                PREFIX, p.inferenceProfileId(), p.inferenceProfileName(), p.typeAsString(), p.statusAsString(),
                p.models().size()));

        String profileId = properties.bedrock().inferenceProfileId();
        if (profileId != null && !profileId.isBlank()) {
            var profile = catalogService.getInferenceProfile(profileId);
            log.info("{} Detail for '{}': arn={} models={}", PREFIX, profileId, profile.inferenceProfileArn(),
                    profile.models().stream().map(m -> m.modelArn()).toList());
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
