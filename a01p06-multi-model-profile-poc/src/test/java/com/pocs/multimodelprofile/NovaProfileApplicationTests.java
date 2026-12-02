package com.pocs.multimodelprofile;

import static org.assertj.core.api.Assertions.assertThat;

import com.pocs.multimodelprofile.service.ChatService;
import com.pocs.multimodelprofile.service.ModelRequestCustomizer;
import com.pocs.multimodelprofile.service.NovaModelRequestCustomizer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("nova")
class NovaProfileApplicationTests {

    @Autowired
    private ChatService chatService;

    @Autowired
    private ModelRequestCustomizer modelRequestCustomizer;

    @Test
    void novaProfileWiresNovaModelIdAndNoOpCustomizer() {
        assertThat(chatService.activeProvider()).isEqualTo("nova");
        assertThat(chatService.activeModelId()).isEqualTo("us.amazon.nova-micro-v1:0");
        assertThat(modelRequestCustomizer).isInstanceOf(NovaModelRequestCustomizer.class);
    }
}
