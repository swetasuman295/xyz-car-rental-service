package com.xyz.carrentalservice.exception;

public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String service, String message) {
        super("External service [" + service + "] failed: " + message);
    }

    public ExternalServiceException(String service, String message, Throwable cause) {
        super("External service [" + service + "] failed: " + message, cause);
    }
}
