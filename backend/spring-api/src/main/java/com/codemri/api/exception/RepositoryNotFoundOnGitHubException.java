package com.codemri.api.exception;

public class RepositoryNotFoundOnGitHubException extends RuntimeException {

    public RepositoryNotFoundOnGitHubException(String message) {
        super(message);
    }
}
