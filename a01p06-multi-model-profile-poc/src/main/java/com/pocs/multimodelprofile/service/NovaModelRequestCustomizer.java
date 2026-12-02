package com.pocs.multimodelprofile.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;

@Component
@ConditionalOnProperty(name = "aws.bedrock.provider", havingValue = "nova", matchIfMissing = true)
public class NovaModelRequestCustomizer implements ModelRequestCustomizer {

    @Override
    public void customize(ConverseRequest.Builder requestBuilder) {
    }
}
