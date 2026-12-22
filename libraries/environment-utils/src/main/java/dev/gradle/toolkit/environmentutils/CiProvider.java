package dev.gradle.toolkit.environmentutils;

/**
 * A supported CI system.
 */
public enum CiProvider {
    /**
     * GitHub Actions.
     */
    GITHUB_ACTIONS,
    /**
     * GitLab CI.
     */
    GITLAB_CI,
    /**
     * Jenkins.
     */
    JENKINS,
    /**
     * Azure Pipelines.
     */
    AZURE_PIPELINES,
    /**
     * Some other system that sets {@code CI}.
     */
    GENERIC,
    /**
     * Not a CI build.
     */
    LOCAL
}
