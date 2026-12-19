package com.finova.exception;

import org.springframework.http.HttpStatus;

public class TooManyRequestsException extends FinovaException {
    public TooManyRequestsException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, message);
    }
}
