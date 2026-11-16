package com.pocs.bedrockruntimesetup.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelResponse;

@Service
public class BedrockInvokeModelService {

    private final BedrockRuntimeClient bedrockRuntimeClient;
    private final ObjectMapper objectMapper;

    public BedrockInvokeModelService(BedrockRuntimeClient bedrockRuntimeClient, ObjectMapper objectMapper) {
        this.bedrockRuntimeClient = bedrockRuntimeClient;
        this.objectMapper = objectMapper;
    }

    public NovaInvokeResponse invoke(String modelId, NovaInvokeRequest requestBody) {
        try {
            byte[] payload = objectMapper.writeValueAsBytes(requestBody);

            InvokeModelRequest request = InvokeModelRequest.builder()
                    .modelId(modelId)
                    .contentType("application/json")
                    .accept("application/json")
                    .body(SdkBytes.fromByteArray(payload))
                    .build();

            InvokeModelResponse response = bedrockRuntimeClient.invokeModel(request);

            return objectMapper.readValue(response.body().asByteArray(), NovaInvokeResponse.class);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Failed to marshal/unmarshal Bedrock InvokeModel payload", e);
        }
    }
}
