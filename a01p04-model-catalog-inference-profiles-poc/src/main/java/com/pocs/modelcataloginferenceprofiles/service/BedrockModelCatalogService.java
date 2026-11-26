package com.pocs.modelcataloginferenceprofiles.service;

import java.util.List;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.bedrock.BedrockClient;
import software.amazon.awssdk.services.bedrock.model.CloudWatchConfig;
import software.amazon.awssdk.services.bedrock.model.FoundationModelSummary;
import software.amazon.awssdk.services.bedrock.model.GetInferenceProfileRequest;
import software.amazon.awssdk.services.bedrock.model.GetInferenceProfileResponse;
import software.amazon.awssdk.services.bedrock.model.InferenceProfileSummary;
import software.amazon.awssdk.services.bedrock.model.InferenceType;
import software.amazon.awssdk.services.bedrock.model.ListFoundationModelsRequest;
import software.amazon.awssdk.services.bedrock.model.ListInferenceProfilesRequest;
import software.amazon.awssdk.services.bedrock.model.LoggingConfig;
import software.amazon.awssdk.services.bedrock.model.PutModelInvocationLoggingConfigurationRequest;

@Service
public class BedrockModelCatalogService {

    private final BedrockClient bedrockClient;

    public BedrockModelCatalogService(BedrockClient bedrockClient) {
        this.bedrockClient = bedrockClient;
    }

    public List<FoundationModelSummary> listFoundationModels() {
        return bedrockClient.listFoundationModels(ListFoundationModelsRequest.builder().build())
                .modelSummaries();
    }

    public boolean supportsOnDemand(FoundationModelSummary model) {
        return model.inferenceTypesSupported().contains(InferenceType.ON_DEMAND);
    }

    public boolean supportsProvisionedThroughput(FoundationModelSummary model) {
        return model.inferenceTypesSupported().contains(InferenceType.PROVISIONED);
    }

    public List<InferenceProfileSummary> listInferenceProfiles() {
        return bedrockClient.listInferenceProfiles(ListInferenceProfilesRequest.builder().build())
                .inferenceProfileSummaries();
    }

    public GetInferenceProfileResponse getInferenceProfile(String inferenceProfileIdentifier) {
        return bedrockClient.getInferenceProfile(GetInferenceProfileRequest.builder()
                .inferenceProfileIdentifier(inferenceProfileIdentifier)
                .build());
    }

    public void enableCloudWatchInvocationLogging(String logGroupName, String roleArn) {
        bedrockClient.putModelInvocationLoggingConfiguration(PutModelInvocationLoggingConfigurationRequest.builder()
                .loggingConfig(LoggingConfig.builder()
                        .cloudWatchConfig(CloudWatchConfig.builder()
                                .logGroupName(logGroupName)
                                .roleArn(roleArn)
                                .build())
                        .textDataDeliveryEnabled(true)
                        .build())
                .build());
    }
}
