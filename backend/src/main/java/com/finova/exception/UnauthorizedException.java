package com.finova.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends FinovaException {
    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
