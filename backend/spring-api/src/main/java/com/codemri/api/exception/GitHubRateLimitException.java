package com.codemri.api.exception;

public class GitHubRateLimitException extends RuntimeException {

    public GitHubRateLimitException(String message) {
        super(message);
    }
}
