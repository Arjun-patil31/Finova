package com.finova.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends FinovaException {
    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
