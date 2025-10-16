package com.nimble.gateway.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenException extends ApiException {
    private final HttpStatus status = HttpStatus.FORBIDDEN;
    public ForbiddenException(String message) { super(message); }
    public HttpStatus getStatus() { return status; }
}