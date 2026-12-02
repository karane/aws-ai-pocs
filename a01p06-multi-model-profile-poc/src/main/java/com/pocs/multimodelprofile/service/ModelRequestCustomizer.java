package com.pocs.multimodelprofile.service;

import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;

public interface ModelRequestCustomizer {

    void customize(ConverseRequest.Builder requestBuilder);
}
