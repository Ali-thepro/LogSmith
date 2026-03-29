package com.logsmith.search.dto.response;

import java.util.List;

public record TopValuesResponse(String field, List<ValueCount> values) {

    public record ValueCount(String value, long count) {}
}
