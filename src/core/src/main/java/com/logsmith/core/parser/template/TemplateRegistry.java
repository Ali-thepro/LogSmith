package com.logsmith.core.parser.template;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

@Slf4j
@Component
public class TemplateRegistry {

    private final ObjectMapper objectMapper;
    private volatile Map<String, ParserTemplate> templates = Map.of();
    private volatile Map<String, List<Pattern>> compiledDetectionPatterns = Map.of();

    public TemplateRegistry(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void loadTemplates() {
        try {
            Map<String, ParserTemplate> loaded = new LinkedHashMap<>();
            Map<String, List<Pattern>> compiled = new LinkedHashMap<>();
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath:templates/*.json");

            for (Resource resource : resources) {
                try {
                    ParserTemplate template = objectMapper.readValue(resource.getInputStream(), ParserTemplate.class);
                    loaded.put(template.getId(), template);

                    List<Pattern> patterns = template.getDetectionPatterns() != null
                            ? template.getDetectionPatterns().stream()
                                .map(p -> {
                                    try { return Pattern.compile(p); }
                                    catch (Exception e) {
                                        log.error("Invalid detection pattern in template {}: {}", template.getId(), p);
                                        return null;
                                    }
                                })
                                .filter(java.util.Objects::nonNull)
                                .toList()
                            : List.of();
                    compiled.put(template.getId(), patterns);

                    log.info("Loaded parser template: {} ({})", template.getId(), template.getName());
                } catch (IOException e) {
                    log.error("Failed to load parser template from {}", resource.getFilename(), e);
                }
            }

            this.templates = Map.copyOf(loaded);
            this.compiledDetectionPatterns = Map.copyOf(compiled);
            log.info("Loaded {} parser templates", templates.size());
        } catch (IOException e) {
            log.error("Failed to scan for parser templates", e);
        }
    }

    public List<ParserTemplate> getAllTemplates() {
        return List.copyOf(templates.values());
    }

    public Optional<ParserTemplate> getTemplate(String id) {
        return Optional.ofNullable(templates.get(id));
    }

    public List<Pattern> getCompiledDetectionPatterns(String templateId) {
        return compiledDetectionPatterns.getOrDefault(templateId, List.of());
    }

    public int getTemplateCount() {
        return templates.size();
    }
}
