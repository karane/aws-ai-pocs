package com.pocs.prompttemplate.prompt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PromptTemplateRegistryTest {

    private final PromptTemplateRegistry registry = new PromptTemplateRegistry();

    @Test
    void loadsBothTemplatesFromClasspathByFilenameKey() {
        assertThat(registry.keys()).contains("summarize", "translate");
    }

    @Test
    void getReturnsTheTemplateRegisteredUnderThatKey() {
        PromptTemplate template = registry.get("summarize");

        assertThat(template.key()).isEqualTo("summarize");
        assertThat(template.rawText()).contains("{text}");
    }

    @Test
    void getThrowsForAnUnknownKey() {
        assertThatThrownBy(() -> registry.get("does-not-exist"))
                .isInstanceOf(PromptTemplateRegistry.NoSuchPromptTemplateException.class)
                .hasMessageContaining("does-not-exist");
    }

    @Test
    void renderDelegatesToTheTemplateAndSubstitutesVariables() {
        String rendered = registry.render("translate", Map.of(
                "source_language", "English",
                "target_language", "Spanish",
                "text", "hello"
        ));

        assertThat(rendered).contains("English", "Spanish", "hello");
        assertThat(rendered).doesNotContain("{source_language}", "{target_language}", "{text}");
    }
}
