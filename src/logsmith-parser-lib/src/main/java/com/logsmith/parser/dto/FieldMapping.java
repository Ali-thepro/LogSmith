package com.logsmith.parser.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FieldMapping {

    private String sourceField;
    private FieldAction action;
    private String rename;

    public enum FieldAction {
        KEEP,
        DROP;
    }
}
