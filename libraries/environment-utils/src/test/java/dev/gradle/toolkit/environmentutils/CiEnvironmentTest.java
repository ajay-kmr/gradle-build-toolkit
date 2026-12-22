package dev.gradle.toolkit.environmentutils;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CiEnvironmentTest {
    private static void check(CiProvider provider, String number, String branch, Map<String, String> env) {
        assertEquals(new CiEnvironment(provider, Optional.ofNullable(number), Optional.ofNullable(branch)),
                CiEnvironment.detect(env));
    }

    @Test
    void detectsGitHubBranchPullRequestAndTag() {
        check(CiProvider.GITHUB_ACTIONS, "7", "main",
                Map.of("GITHUB_ACTIONS", "true", "GITHUB_RUN_NUMBER", "7", "GITHUB_REF_NAME", "main", "GITHUB_HEAD_REF", ""));
        check(CiProvider.GITHUB_ACTIONS, null, "feature",
                Map.of("GITHUB_ACTIONS", "true", "GITHUB_REF_NAME", "12/merge", "GITHUB_HEAD_REF", "feature"));
        check(CiProvider.GITHUB_ACTIONS, null, null,
                Map.of("GITHUB_ACTIONS", "true", "GITHUB_REF_NAME", "v1", "GITHUB_REF_TYPE", "tag"));
    }

    @Test
    void detectsGitLab() {
        check(CiProvider.GITLAB_CI, "3", "main", Map.of("GITLAB_CI", "true", "CI_PIPELINE_IID", "3", "CI_COMMIT_BRANCH", "main"));
    }

    @Test
    void detectsJenkins() {
        check(CiProvider.JENKINS, "9", "dev", Map.of("JENKINS_URL", "http://j", "BUILD_NUMBER", "9", "BRANCH_NAME", "dev"));
    }

    @Test
    void detectsAzure() {
        check(CiProvider.AZURE_PIPELINES, "1.2", "main",
                Map.of("TF_BUILD", "True", "BUILD_BUILDNUMBER", "1.2", "BUILD_SOURCEBRANCH", "refs/heads/main"));
        check(CiProvider.AZURE_PIPELINES, null, null, Map.of("TF_BUILD", "True", "BUILD_SOURCEBRANCH", "refs/tags/v1"));
    }

    @Test
    void fallsBack() {
        assertTrue(CiEnvironment.detect(Map.of("CI", "true")).isCi());
        assertFalse(CiEnvironment.detect(Map.of("CI", "false")).isCi());
        check(CiProvider.LOCAL, null, null, Map.of());
    }
}
