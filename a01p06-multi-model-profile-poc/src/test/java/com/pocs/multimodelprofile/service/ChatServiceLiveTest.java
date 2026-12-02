package com.pocs.multimodelprofile.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("nova")
@EnabledIfEnvironmentVariable(named = "AWS_ACCESS_KEY_ID", matches = ".+")
class ChatServiceLiveTest {

    @Autowired
    private ChatService chatService;

    @Test
    void chatsSuccessfullyAgainstLiveBedrockOnTheNovaProfile() {
        String reply = chatService.chat("Be terse.", "Reply with exactly the word: pong");

        assertThat(reply).isNotBlank();
    }
}
