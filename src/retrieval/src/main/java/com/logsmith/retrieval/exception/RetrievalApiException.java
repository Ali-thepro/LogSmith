package com.logsmith.retrieval.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class RetrievalApiException extends RuntimeException {

    private final HttpStatus status;

    public RetrievalApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
