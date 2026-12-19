package com.finova.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends FinovaException {
    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
