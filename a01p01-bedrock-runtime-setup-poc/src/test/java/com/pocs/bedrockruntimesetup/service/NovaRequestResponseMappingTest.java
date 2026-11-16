package com.pocs.bedrockruntimesetup.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NovaRequestResponseMappingTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void serializesUserPromptRequestWithSchemaVersionAndMessages() throws Exception {
        NovaInvokeRequest request = NovaInvokeRequest.userPrompt("hello", 128);

        String json = objectMapper.writeValueAsString(request);

        assertThat(json).contains("\"schemaVersion\":\"messages-v1\"");
        assertThat(json).contains("\"maxTokens\":128");
        assertThat(json).contains("\"role\":\"user\"");
        assertThat(json).contains("\"text\":\"hello\"");
    }

    @Test
    void deserializesResponseBodyAndExtractsFirstText() throws Exception {
        String body = """
                {
                  "output": {
                    "message": {
                      "role": "assistant",
                      "content": [ { "text": "Hello from Bedrock" } ]
                    }
                  },
                  "stopReason": "end_turn"
                }
                """;

        NovaInvokeResponse response = objectMapper.readValue(body, NovaInvokeResponse.class);

        assertThat(response.firstText()).isEqualTo("Hello from Bedrock");
        assertThat(response.role()).isEqualTo("assistant");
    }

    @Test
    void firstTextReturnsEmptyStringWhenOutputIsMissing() throws Exception {
        NovaInvokeResponse response = new NovaInvokeResponse(null, "end_turn");

        assertThat(response.firstText()).isEmpty();
    }
}
