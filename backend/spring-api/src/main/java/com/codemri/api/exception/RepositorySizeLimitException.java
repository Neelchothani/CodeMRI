package com.codemri.api.exception;

public class RepositorySizeLimitException extends RuntimeException {

    public RepositorySizeLimitException(String message) {
        super(message);
    }
}
