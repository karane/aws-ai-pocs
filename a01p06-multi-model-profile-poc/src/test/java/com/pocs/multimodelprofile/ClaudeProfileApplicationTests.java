package com.pocs.multimodelprofile;

import static org.assertj.core.api.Assertions.assertThat;

import com.pocs.multimodelprofile.service.ChatService;
import com.pocs.multimodelprofile.service.ClaudeModelRequestCustomizer;
import com.pocs.multimodelprofile.service.ModelRequestCustomizer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("claude")
class ClaudeProfileApplicationTests {

    @Autowired
    private ChatService chatService;

    @Autowired
    private ModelRequestCustomizer modelRequestCustomizer;

    @Test
    void claudeProfileWiresClaudeModelIdAndTopKCustomizer() {
        assertThat(chatService.activeProvider()).isEqualTo("claude");
        assertThat(chatService.activeModelId()).isEqualTo("us.anthropic.claude-haiku-4-5-20251001-v1:0");
        assertThat(modelRequestCustomizer).isInstanceOf(ClaudeModelRequestCustomizer.class);
    }
}
