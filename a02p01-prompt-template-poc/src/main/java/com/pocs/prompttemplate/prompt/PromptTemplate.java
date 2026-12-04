package com.pocs.prompttemplate.prompt;

import java.util.Map;
import org.apache.commons.text.StringSubstitutor;

public class PromptTemplate {

    private final String key;
    private final String rawText;

    public PromptTemplate(String key, String rawText) {
        this.key = key;
        this.rawText = rawText;
    }

    public String key() {
        return key;
    }

    public String rawText() {
        return rawText;
    }

    public String render(Map<String, ?> variables) {
        StringSubstitutor substitutor = new StringSubstitutor(variables, "{", "}");
        substitutor.setEnableUndefinedVariableException(false);
        substitutor.setDisableSubstitutionInValues(true);
        return substitutor.replace(rawText);
    }
}
