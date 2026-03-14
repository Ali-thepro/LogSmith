package com.logsmith.core.dto.parser;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RedactionRulesDto {

    private List<RedactionRule> rules;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RedactionRule {
        private String id;
        private RedactionType type;
        private String builtInType;
        private String pattern;
        private String replacement;
        private RedactionScope scope;
        private List<String> scopeFields;

        @Builder.Default
        private boolean enabled = true;
    }

    public enum RedactionType {
        BUILT_IN,
        CUSTOM
    }

    public enum RedactionScope {
        GLOBAL,
        FIELD
    }
}
