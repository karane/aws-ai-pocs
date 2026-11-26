package com.pocs.modelcataloginferenceprofiles.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.bedrock.BedrockClient;
import software.amazon.awssdk.services.bedrock.model.CloudWatchConfig;
import software.amazon.awssdk.services.bedrock.model.FoundationModelSummary;
import software.amazon.awssdk.services.bedrock.model.GetInferenceProfileRequest;
import software.amazon.awssdk.services.bedrock.model.GetInferenceProfileResponse;
import software.amazon.awssdk.services.bedrock.model.InferenceProfileSummary;
import software.amazon.awssdk.services.bedrock.model.InferenceType;
import software.amazon.awssdk.services.bedrock.model.ListFoundationModelsResponse;
import software.amazon.awssdk.services.bedrock.model.ListInferenceProfilesResponse;
import software.amazon.awssdk.services.bedrock.model.LoggingConfig;
import software.amazon.awssdk.services.bedrock.model.PutModelInvocationLoggingConfigurationRequest;

@ExtendWith(MockitoExtension.class)
class BedrockModelCatalogServiceTest {

    @Mock
    private BedrockClient bedrockClient;

    @Test
    void listsFoundationModelSummaries() {
        FoundationModelSummary model = FoundationModelSummary.builder()
                .modelId("amazon.nova-micro-v1:0")
                .providerName("Amazon")
                .inferenceTypesSupported(InferenceType.ON_DEMAND)
                .responseStreamingSupported(true)
                .build();

        when(bedrockClient.listFoundationModels(any(software.amazon.awssdk.services.bedrock.model.ListFoundationModelsRequest.class)))
                .thenReturn(ListFoundationModelsResponse.builder().modelSummaries(model).build());

        BedrockModelCatalogService service = new BedrockModelCatalogService(bedrockClient);

        List<FoundationModelSummary> models = service.listFoundationModels();

        assertThat(models).hasSize(1);
        assertThat(models.get(0).modelId()).isEqualTo("amazon.nova-micro-v1:0");
    }

    @Test
    void detectsOnDemandAndProvisionedThroughputSupport() {
        BedrockModelCatalogService service = new BedrockModelCatalogService(bedrockClient);

        FoundationModelSummary onDemandOnly = FoundationModelSummary.builder()
                .modelId("m1")
                .inferenceTypesSupported(InferenceType.ON_DEMAND)
                .build();
        FoundationModelSummary provisionedOnly = FoundationModelSummary.builder()
                .modelId("m2")
                .inferenceTypesSupported(InferenceType.PROVISIONED)
                .build();

        assertThat(service.supportsOnDemand(onDemandOnly)).isTrue();
        assertThat(service.supportsProvisionedThroughput(onDemandOnly)).isFalse();

        assertThat(service.supportsOnDemand(provisionedOnly)).isFalse();
        assertThat(service.supportsProvisionedThroughput(provisionedOnly)).isTrue();
    }

    @Test
    void listsInferenceProfileSummaries() {
        InferenceProfileSummary profile = InferenceProfileSummary.builder()
                .inferenceProfileId("us.amazon.nova-micro-v1:0")
                .inferenceProfileName("US Nova Micro")
                .build();

        when(bedrockClient.listInferenceProfiles(any(software.amazon.awssdk.services.bedrock.model.ListInferenceProfilesRequest.class)))
                .thenReturn(ListInferenceProfilesResponse.builder().inferenceProfileSummaries(profile).build());

        BedrockModelCatalogService service = new BedrockModelCatalogService(bedrockClient);

        List<InferenceProfileSummary> profiles = service.listInferenceProfiles();

        assertThat(profiles).hasSize(1);
        assertThat(profiles.get(0).inferenceProfileId()).isEqualTo("us.amazon.nova-micro-v1:0");
    }

    @Test
    void getsInferenceProfileByIdentifier() {
        when(bedrockClient.getInferenceProfile(any(GetInferenceProfileRequest.class)))
                .thenReturn(GetInferenceProfileResponse.builder()
                        .inferenceProfileId("us.amazon.nova-micro-v1:0")
                        .inferenceProfileArn("arn:aws:bedrock:us-east-2:111122223333:inference-profile/us.amazon.nova-micro-v1:0")
                        .build());

        BedrockModelCatalogService service = new BedrockModelCatalogService(bedrockClient);

        GetInferenceProfileResponse response = service.getInferenceProfile("us.amazon.nova-micro-v1:0");

        ArgumentCaptor<GetInferenceProfileRequest> captor = ArgumentCaptor.forClass(GetInferenceProfileRequest.class);
        verify(bedrockClient).getInferenceProfile(captor.capture());
        assertThat(captor.getValue().inferenceProfileIdentifier()).isEqualTo("us.amazon.nova-micro-v1:0");
        assertThat(response.inferenceProfileArn()).contains("inference-profile/us.amazon.nova-micro-v1:0");
    }

    @Test
    void enablesCloudWatchInvocationLoggingWithGivenLogGroupAndRole() {
        BedrockModelCatalogService service = new BedrockModelCatalogService(bedrockClient);

        service.enableCloudWatchInvocationLogging("/aws/bedrock/invocation-logs", "arn:aws:iam::111122223333:role/bedrock-logging");

        ArgumentCaptor<PutModelInvocationLoggingConfigurationRequest> captor =
                ArgumentCaptor.forClass(PutModelInvocationLoggingConfigurationRequest.class);
        verify(bedrockClient).putModelInvocationLoggingConfiguration(captor.capture());

        LoggingConfig loggingConfig = captor.getValue().loggingConfig();
        CloudWatchConfig cloudWatchConfig = loggingConfig.cloudWatchConfig();
        assertThat(cloudWatchConfig.logGroupName()).isEqualTo("/aws/bedrock/invocation-logs");
        assertThat(cloudWatchConfig.roleArn()).isEqualTo("arn:aws:iam::111122223333:role/bedrock-logging");
        assertThat(loggingConfig.textDataDeliveryEnabled()).isTrue();
    }
}
