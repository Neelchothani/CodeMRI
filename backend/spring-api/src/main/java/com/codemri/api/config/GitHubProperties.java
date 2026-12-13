package com.codemri.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "codemri.github")
public record GitHubProperties(
        String apiBaseUrl,
        String token,
        int timeoutMs,
        long maxRepoSizeKb
) {
    public GitHubProperties {
        if (apiBaseUrl == null || apiBaseUrl.isBlank()) {
            apiBaseUrl = "https://api.github.com";
        }
        if (timeoutMs <= 0) {
            timeoutMs = 5000;
        }
        if (maxRepoSizeKb <= 0) {
            maxRepoSizeKb = 512000L;
        }
    }
}
