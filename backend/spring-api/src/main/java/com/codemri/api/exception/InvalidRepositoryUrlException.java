package com.codemri.api.exception;

public class InvalidRepositoryUrlException extends RuntimeException {

    public InvalidRepositoryUrlException(String message) {
        super(message);
    }
}
