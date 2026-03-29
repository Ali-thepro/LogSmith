package com.logsmith.search.dto.response;

public record FieldInfo(
        String name,
        String type,
        boolean searchable
) {}
