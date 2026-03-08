package com.logsmith.core.unit.parser.template;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.parser.template.ParserTemplate;
import com.logsmith.core.parser.template.TemplateRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateRegistryTest {

    private TemplateRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new TemplateRegistry(new ObjectMapper());
        registry.loadTemplates();
    }

    @Test
    @DisplayName("should load all 7 templates from classpath")
    void shouldLoadAllTemplates() {
        assertThat(registry.getTemplateCount()).isEqualTo(7);
    }

    @Test
    @DisplayName("should return all templates as list")
    void shouldReturnAllTemplates() {
        List<ParserTemplate> templates = registry.getAllTemplates();
        assertThat(templates).hasSize(7);

        List<String> ids = templates.stream().map(ParserTemplate::getId).toList();
        assertThat(ids).contains(
                "nginx-access",
                "apache-combined",
                "syslog-rfc3164",
                "syslog-rfc5424",
                "json-structured",
                "docker-container",
                "kubernetes-pod"
        );
    }

    @Test
    @DisplayName("should find template by ID")
    void shouldFindTemplateById() {
        Optional<ParserTemplate> template = registry.getTemplate("nginx-access");
        assertThat(template).isPresent();
        assertThat(template.get().getName()).isEqualTo("Nginx Access Log");
        assertThat(template.get().getCategory()).isEqualTo("WEB_SERVER");
        assertThat(template.get().getPattern()).isNotBlank();
        assertThat(template.get().getSampleLogs()).isNotEmpty();
        assertThat(template.get().getExpectedFields()).isNotEmpty();
        assertThat(template.get().getSuggestedTimestampField()).isNotBlank();
    }

    @Test
    @DisplayName("should return empty for unknown template ID")
    void shouldReturnEmptyForUnknownId() {
        Optional<ParserTemplate> template = registry.getTemplate("nonexistent");
        assertThat(template).isEmpty();
    }

    @Test
    @DisplayName("should load nginx-access template with detection patterns")
    void shouldLoadNginxWithDetectionPatterns() {
        ParserTemplate template = registry.getTemplate("nginx-access").orElseThrow();
        assertThat(template.getDetectionPatterns()).isNotEmpty();
    }

    @Test
    @DisplayName("should load JSON templates without detection patterns")
    void shouldLoadJsonTemplatesWithoutDetection() {
        ParserTemplate template = registry.getTemplate("json-structured").orElseThrow();
        assertThat(template.getDetectionPatterns()).isEmpty();
        assertThat(template.getPattern()).isNull();
    }
}
