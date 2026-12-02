package com.pocs.multimodelprofile.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;

@Component
@ConditionalOnProperty(name = "aws.bedrock.provider", havingValue = "claude")
public class ClaudeModelRequestCustomizer implements ModelRequestCustomizer {

    @Override
    public void customize(ConverseRequest.Builder requestBuilder) {
        requestBuilder.additionalModelRequestFields(Document.mapBuilder()
                .putNumber("top_k", 250)
                .build());
    }
}
