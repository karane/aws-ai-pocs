package com.pocs.prompttemplate.prompt;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PromptTemplateTest {

    @Test
    void renderSubstitutesEveryPlaceholderPresentInVariables() {
        PromptTemplate template = new PromptTemplate("greeting", "Hello {name}, welcome to {place}.");

        String rendered = template.render(Map.of("name", "Ada", "place", "Bedrock"));

        assertThat(rendered).isEqualTo("Hello Ada, welcome to Bedrock.");
    }

    @Test
    void renderLeavesUnknownPlaceholdersUntouchedInsteadOfThrowing() {
        PromptTemplate template = new PromptTemplate("greeting", "Hello {name}, your code is {otp}.");

        String rendered = template.render(Map.of("name", "Ada"));

        assertThat(rendered).isEqualTo("Hello Ada, your code is {otp}.");
    }

    @Test
    void renderWithNoMatchingVariablesReturnsRawTextUnchanged() {
        PromptTemplate template = new PromptTemplate("static", "No placeholders here.");

        String rendered = template.render(Map.of("unused", "value"));

        assertThat(rendered).isEqualTo("No placeholders here.");
    }

    @Test
    void keyAndRawTextAccessorsReturnConstructorValues() {
        PromptTemplate template = new PromptTemplate("mykey", "raw {x}");

        assertThat(template.key()).isEqualTo("mykey");
        assertThat(template.rawText()).isEqualTo("raw {x}");
    }
}
