package com.pocs.bedrockruntimesetup.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NovaInvokeResponse(Output output, String stopReason) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Output(Message message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(String role, List<ContentPart> content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ContentPart(String text) {
    }

    public String firstText() {
        if (output == null || output.message() == null) {
            return "";
        }
        List<ContentPart> content = output.message().content();
        return content == null || content.isEmpty() ? "" : content.get(0).text();
    }

    public String role() {
        return output == null || output.message() == null ? null : output.message().role();
    }
}
