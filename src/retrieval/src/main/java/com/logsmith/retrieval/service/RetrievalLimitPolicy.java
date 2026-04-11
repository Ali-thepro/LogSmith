package com.logsmith.retrieval.service;

import com.logsmith.retrieval.config.RetrievalProperties;
import com.logsmith.retrieval.exception.RetrievalApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class RetrievalLimitPolicy {

    private final RetrievalProperties properties;

    public RetrievalLimitPolicy(RetrievalProperties properties) {
        this.properties = properties;
    }

    public void validateCreateRequest(Instant from, Instant to, int ttlHours, Long maxRecords) {
        if (from == null || to == null) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "from and to are required");
        }
        if (!from.isBefore(to)) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "from must be before to");
        }

        RetrievalProperties.Limits limits = properties.limits();
        if (ttlHours < limits.ttlHoursMin() || ttlHours > limits.ttlHoursMax()) {
            throw new RetrievalApiException(
                    HttpStatus.BAD_REQUEST,
                    "ttlHours must be between " + limits.ttlHoursMin() + " and " + limits.ttlHoursMax()
            );
        }

        long days = Duration.between(from, to).toDays();
        if (days > limits.maxWindowDays()) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "Time window exceeds max allowed days");
        }

        if (maxRecords != null && maxRecords > limits.maxRecordsMax()) {
            throw new RetrievalApiException(
                    HttpStatus.BAD_REQUEST,
                    "maxRecords cannot exceed " + limits.maxRecordsMax()
            );
        }
    }
}
