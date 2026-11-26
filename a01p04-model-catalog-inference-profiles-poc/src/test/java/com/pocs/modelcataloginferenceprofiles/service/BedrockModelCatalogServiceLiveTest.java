package com.pocs.modelcataloginferenceprofiles.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.services.bedrock.model.FoundationModelSummary;
import software.amazon.awssdk.services.bedrock.model.InferenceProfileSummary;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class BedrockModelCatalogServiceLiveTest {

    @Autowired
    private BedrockModelCatalogService catalogService;

    @Test
    void listsAtLeastOneFoundationModelFromLiveBedrock() {
        List<FoundationModelSummary> models = catalogService.listFoundationModels();

        assertThat(models).isNotEmpty();
        assertThat(models).anyMatch(m -> !m.inferenceTypesSupported().isEmpty());
    }

    @Test
    void listsInferenceProfilesFromLiveBedrock() {
        List<InferenceProfileSummary> profiles = catalogService.listInferenceProfiles();

        assertThat(profiles).isNotNull();
    }
}
