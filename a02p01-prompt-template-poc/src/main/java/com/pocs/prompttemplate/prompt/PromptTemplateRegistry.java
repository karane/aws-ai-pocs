package com.pocs.prompttemplate.prompt;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

@Component
public class PromptTemplateRegistry {

    private static final String LOCATION_PATTERN = "classpath:prompts/*.txt";

    private final Map<String, PromptTemplate> templatesByKey;

    public PromptTemplateRegistry() {
        this.templatesByKey = loadTemplates();
    }

    public Set<String> keys() {
        return templatesByKey.keySet();
    }

    public PromptTemplate get(String key) {
        PromptTemplate template = templatesByKey.get(key);
        if (template == null) {
            throw new NoSuchPromptTemplateException(key, templatesByKey.keySet());
        }
        return template;
    }

    public String render(String key, Map<String, ?> variables) {
        return get(key).render(variables);
    }

    private Map<String, PromptTemplate> loadTemplates() {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources(LOCATION_PATTERN);

            Map<String, PromptTemplate> loaded = new LinkedHashMap<>();
            for (Resource resource : resources) {
                String key = keyFor(resource.getFilename());
                String text = readText(resource);
                loaded.put(key, new PromptTemplate(key, text));
            }
            return loaded;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load prompt templates from " + LOCATION_PATTERN, e);
        }
    }

    private String keyFor(String filename) {
        if (filename == null || !filename.endsWith(".txt")) {
            throw new IllegalStateException("Unexpected prompt template resource name: " + filename);
        }
        return filename.substring(0, filename.length() - ".txt".length());
    }

    private String readText(Resource resource) throws IOException {
        try (InputStream in = resource.getInputStream()) {
            return StreamUtils.copyToString(in, StandardCharsets.UTF_8);
        }
    }

    public static class NoSuchPromptTemplateException extends RuntimeException {
        public NoSuchPromptTemplateException(String key, Set<String> knownKeys) {
            super("No prompt template registered under key '" + key + "'. Known keys: " + knownKeys);
        }
    }
}
