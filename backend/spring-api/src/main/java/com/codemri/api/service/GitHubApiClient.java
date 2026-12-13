package com.codemri.api.service;

import com.codemri.api.config.GitHubProperties;
import com.codemri.api.dto.GitHubRepoApiResponse;
import com.codemri.api.dto.GitHubRepositoryMetadata;
import com.codemri.api.exception.ExternalServiceException;
import com.codemri.api.exception.GitHubRateLimitException;
import com.codemri.api.exception.InvalidRepositoryUrlException;
import com.codemri.api.exception.RepositoryNotFoundOnGitHubException;
import com.codemri.api.exception.RepositorySizeLimitException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

@Service
public class GitHubApiClient {

    private static final Logger log = LoggerFactory.getLogger(GitHubApiClient.class);
    private static final Pattern SAFE_OWNER_PATTERN = Pattern.compile("^[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?$");
    private static final Pattern SAFE_REPO_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{1,128}$");

    private final RestClient githubRestClient;
    private final GitHubProperties properties;

    public GitHubApiClient(RestClient githubRestClient, GitHubProperties properties) {
        this.githubRestClient = githubRestClient;
        this.properties = properties;
    }

    public GitHubRepositoryMetadata fetchRepositoryMetadata(String owner, String repoName) {
        validateOwnerAndRepo(owner, repoName);

        try {
            ResponseEntity<GitHubRepoApiResponse> response = githubRestClient.get()
                    .uri("/repos/{owner}/{repo}", owner, repoName)
                    .retrieve()
                    .toEntity(GitHubRepoApiResponse.class);

            GitHubRepoApiResponse body = response.getBody();
            if (body == null) {
                throw new ExternalServiceException(
                        HttpStatus.BAD_GATEWAY,
                        "GitHub API returned an empty response for " + owner + "/" + repoName
                );
            }

            if (body.isPrivate()) {
                throw new RepositoryNotFoundOnGitHubException(
                        "Repository '" + owner + "/" + repoName + "' is private. Only public repositories are supported."
                );
            }

            if (body.size() != null && body.size() > properties.maxRepoSizeKb()) {
                throw new RepositorySizeLimitException(
                        "Repository '" + owner + "/" + repoName + "' size (" + body.size()
                                + " KB) exceeds maximum allowed limit (" + properties.maxRepoSizeKb() + " KB)."
                );
            }

            String resolvedOwner = body.owner() != null && body.owner().login() != null
                    ? body.owner().login()
                    : owner;
            String resolvedName = body.name() != null ? body.name() : repoName;
            String canonicalUrl = "https://github.com/" + resolvedOwner + "/" + resolvedName;

            return new GitHubRepositoryMetadata(
                    resolvedOwner,
                    resolvedName,
                    canonicalUrl,
                    body.description(),
                    body.defaultBranch(),
                    body.language(),
                    body.stargazersCount(),
                    body.forksCount(),
                    body.openIssuesCount(),
                    body.size(),
                    body.createdAt(),
                    body.updatedAt()
            );
        } catch (HttpClientErrorException ex) {
            throw translateClientError(ex, owner, repoName);
        } catch (HttpServerErrorException ex) {
            log.warn("GitHub API server error for {}/{}: {}", owner, repoName, ex.getStatusCode());
            throw new ExternalServiceException(
                    HttpStatus.BAD_GATEWAY,
                    "GitHub API returned an upstream server error (" + ex.getStatusCode().value() + ")."
            );
        } catch (ResourceAccessException ex) {
            log.warn("Network failure reaching GitHub API for {}/{}: {}", owner, repoName, ex.getMessage());
            throw new ExternalServiceException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to reach GitHub API to verify repository metadata. Check network connectivity."
            );
        }
    }

    private RuntimeException translateClientError(
            HttpClientErrorException ex,
            String owner,
            String repoName
    ) {
        int code = ex.getStatusCode().value();
        HttpHeaders headers = ex.getResponseHeaders();
        String remaining = headers != null ? headers.getFirst("X-RateLimit-Remaining") : null;
        String resetHeader = headers != null ? headers.getFirst("X-RateLimit-Reset") : null;
        String body = ex.getResponseBodyAsString();

        boolean rateLimited = code == 429
                || "0".equals(remaining)
                || (code == 403 && body != null && body.toLowerCase().contains("rate limit"));

        if (rateLimited) {
            String resetHint = formatResetTime(resetHeader);
            return new GitHubRateLimitException(
                    "GitHub API rate limit exceeded" + resetHint
                            + ". Configure GITHUB_API_TOKEN in .env to increase your hourly quota."
            );
        }

        if (code == 404) {
            return new RepositoryNotFoundOnGitHubException(
                    "GitHub repository '" + owner + "/" + repoName + "' was not found or is private."
            );
        }

        if (code == 403 || code == 401) {
            return new ExternalServiceException(
                    HttpStatus.BAD_GATEWAY,
                    "GitHub API denied access for '" + owner + "/" + repoName + "' (HTTP " + code + ")."
            );
        }

        return new ExternalServiceException(
                HttpStatus.BAD_GATEWAY,
                "GitHub API rejected request for '" + owner + "/" + repoName + "' (HTTP " + code + ")."
        );
    }

    private void validateOwnerAndRepo(String owner, String repoName) {
        if (owner == null || !SAFE_OWNER_PATTERN.matcher(owner).matches()) {
            throw new InvalidRepositoryUrlException("Invalid GitHub repository owner.");
        }
        if (repoName == null || !SAFE_REPO_PATTERN.matcher(repoName).matches()
                || ".".equals(repoName) || "..".equals(repoName) || repoName.contains("..")) {
            throw new InvalidRepositoryUrlException("Invalid GitHub repository name.");
        }
    }

    private String formatResetTime(String resetEpochSeconds) {
        if (resetEpochSeconds == null || resetEpochSeconds.isBlank()) {
            return "";
        }
        try {
            long epoch = Long.parseLong(resetEpochSeconds.trim());
            String formatted = DateTimeFormatter.ISO_INSTANT.format(
                    Instant.ofEpochSecond(epoch).atOffset(ZoneOffset.UTC)
            );
            return " (resets at " + formatted + ")";
        } catch (NumberFormatException ex) {
            return "";
        }
    }
}
