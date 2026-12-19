package com.finova.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends FinovaException {
    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
