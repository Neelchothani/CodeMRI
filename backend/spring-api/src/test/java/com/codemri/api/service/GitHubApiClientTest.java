package com.codemri.api.service;

import com.codemri.api.config.GitHubProperties;
import com.codemri.api.dto.GitHubRepositoryMetadata;
import com.codemri.api.exception.GitHubRateLimitException;
import com.codemri.api.exception.RepositoryNotFoundOnGitHubException;
import com.codemri.api.exception.RepositorySizeLimitException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GitHubApiClientTest {

    private MockRestServiceServer mockServer;
    private GitHubApiClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.github.com");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        GitHubProperties properties = new GitHubProperties("https://api.github.com", null, 5000, 10000L);
        client = new GitHubApiClient(builder.build(), properties);
    }

    @Test
    void fetchesAndMapsGitHubRepositoryMetadata() {
        mockServer.expect(requestTo("https://api.github.com/repos/vercel/next.js"))
                .andRespond(withSuccess("""
                        {
                          "name": "next.js",
                          "full_name": "vercel/next.js",
                          "html_url": "https://github.com/vercel/next.js",
                          "description": "The React Framework",
                          "default_branch": "canary",
                          "language": "JavaScript",
                          "stargazers_count": 130000,
                          "forks_count": 28000,
                          "open_issues_count": 3200,
                          "size": 5000,
                          "private": false,
                          "created_at": "2016-10-05T23:32:51Z",
                          "updated_at": "2026-12-13T10:00:00Z",
                          "owner": { "login": "vercel" }
                        }
                        """, MediaType.APPLICATION_JSON));

        GitHubRepositoryMetadata metadata = client.fetchRepositoryMetadata("vercel", "next.js");

        assertThat(metadata.owner()).isEqualTo("vercel");
        assertThat(metadata.name()).isEqualTo("next.js");
        assertThat(metadata.defaultBranch()).isEqualTo("canary");
        assertThat(metadata.primaryLanguage()).isEqualTo("JavaScript");
        assertThat(metadata.starsCount()).isEqualTo(130000);
        assertThat(metadata.forksCount()).isEqualTo(28000);
        assertThat(metadata.openIssuesCount()).isEqualTo(3200);
        assertThat(metadata.sizeKb()).isEqualTo(5000L);
        mockServer.verify();
    }

    @Test
    void throwsNotFoundForMissingGitHubRepo() {
        mockServer.expect(requestTo("https://api.github.com/repos/octocat/does-not-exist"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.fetchRepositoryMetadata("octocat", "does-not-exist"))
                .isInstanceOf(RepositoryNotFoundOnGitHubException.class);
        mockServer.verify();
    }

    @Test
    void throwsRateLimitExceptionWhenQuotaExhausted() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("X-RateLimit-Remaining", "0");
        headers.add("X-RateLimit-Reset", "1797163200");

        mockServer.expect(requestTo("https://api.github.com/repos/octocat/Hello-World"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).headers(headers).body("{\"message\":\"API rate limit exceeded\"}"));

        assertThatThrownBy(() -> client.fetchRepositoryMetadata("octocat", "Hello-World"))
                .isInstanceOf(GitHubRateLimitException.class)
                .hasMessageContaining("rate limit");
        mockServer.verify();
    }

    @Test
    void rejectsRepositoryExceedingMaxSizeLimit() {
        mockServer.expect(requestTo("https://api.github.com/repos/org/huge-repo"))
                .andRespond(withSuccess("""
                        {
                          "name": "huge-repo",
                          "size": 25000,
                          "private": false,
                          "owner": { "login": "org" }
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.fetchRepositoryMetadata("org", "huge-repo"))
                .isInstanceOf(RepositorySizeLimitException.class);
        mockServer.verify();
    }
}
