package com.logsmith.search.dto.response;

public record StatsResponse(String field, double min, double max, double avg, double sum, long count) {}
