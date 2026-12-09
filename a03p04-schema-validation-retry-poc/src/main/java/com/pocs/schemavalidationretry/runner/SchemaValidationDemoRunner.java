package com.pocs.schemavalidationretry.runner;

import com.pocs.schemavalidationretry.config.BedrockProperties;
import com.pocs.schemavalidationretry.service.ProductReview;
import com.pocs.schemavalidationretry.service.ReviewExtractionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;

@Component
public class SchemaValidationDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaValidationDemoRunner.class);
    private static final String PREFIX = "[a03p04]";
    private static final String REVIEW = "These wireless earbuds died after two weeks and the companion app never "
            + "connected reliably. Returning them for a refund.";

    private final ReviewExtractionService extractionService;
    private final BedrockProperties properties;

    public SchemaValidationDemoRunner(ReviewExtractionService extractionService, BedrockProperties properties) {
        this.extractionService = extractionService;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        if (!credentialsResolvable()) {
            log.info("{} No resolvable AWS credentials found (default credentials provider chain). Skipping live extraction call.", PREFIX);
            return;
        }

        log.info("{} Credentials resolved. Extracting structured review data with model '{}' in region '{}'...",
                PREFIX, properties.bedrock().modelId(), properties.region());

        try {
            ProductReview review = extractionService.extract(properties.bedrock().modelId(), REVIEW);
            log.info("{} Validated extraction: productName='{}', rating={}, sentiment='{}', confidenceScore={}, summary='{}'",
                    PREFIX, review.productName(), review.rating(), review.sentiment(), review.confidenceScore(), review.summary());
        } catch (Exception e) {
            log.warn("{} Extraction call failed ({}: {}). Check model access, model ID, and IAM permissions.",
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
