package com.finova.exception;

import org.springframework.http.HttpStatus;

public class FinovaException extends RuntimeException {

    private final HttpStatus status;

    public FinovaException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
