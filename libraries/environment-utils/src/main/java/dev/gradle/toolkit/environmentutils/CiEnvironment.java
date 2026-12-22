package dev.gradle.toolkit.environmentutils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The CI system a build runs on.
 *
 * @param provider    the detected system
 * @param buildNumber the build number, if known
 * @param branch      the branch name without {@code refs/heads/}, if known
 */
public record CiEnvironment(CiProvider provider, Optional<String> buildNumber, Optional<String> branch) {
    /**
     * Every variable that {@link #detect} reads.
     */
    public static final List<String> VARIABLES = List.of("CI", "GITHUB_ACTIONS", "GITHUB_RUN_NUMBER", "GITHUB_HEAD_REF",
            "GITHUB_REF_NAME", "GITHUB_REF_TYPE", "GITLAB_CI", "CI_PIPELINE_IID", "CI_COMMIT_BRANCH",
            "CI_MERGE_REQUEST_SOURCE_BRANCH_NAME", "JENKINS_URL", "BUILD_NUMBER", "CHANGE_BRANCH", "BRANCH_NAME",
            "TF_BUILD", "BUILD_BUILDNUMBER", "SYSTEM_PULLREQUEST_SOURCEBRANCH", "BUILD_SOURCEBRANCH");

    /**
     * Returns whether this is a CI build.
     */
    public boolean isCi() {
        return provider != CiProvider.LOCAL;
    }

    /**
     * Detects the system from environment variables. For a pull request, the branch is its source branch.
     */
    public static CiEnvironment detect(Map<String, String> env) {
        if (isTrue(env, "GITHUB_ACTIONS")) {
            String ref = "tag".equals(env.get("GITHUB_REF_TYPE")) ? null : "GITHUB_REF_NAME";
            return of(CiProvider.GITHUB_ACTIONS, env, "GITHUB_RUN_NUMBER", "GITHUB_HEAD_REF", ref);
        }
        if (isTrue(env, "GITLAB_CI")) {
            return of(CiProvider.GITLAB_CI, env, "CI_PIPELINE_IID",
                    "CI_MERGE_REQUEST_SOURCE_BRANCH_NAME", "CI_COMMIT_BRANCH");
        }
        if (value(env, "JENKINS_URL").isPresent()) {
            return of(CiProvider.JENKINS, env, "BUILD_NUMBER", "CHANGE_BRANCH", "BRANCH_NAME");
        }
        if (isTrue(env, "TF_BUILD")) {
            return of(CiProvider.AZURE_PIPELINES, env, "BUILD_BUILDNUMBER",
                    "SYSTEM_PULLREQUEST_SOURCEBRANCH", "BUILD_SOURCEBRANCH");
        }
        CiProvider fallback = isTrue(env, "CI") || "1".equals(env.get("CI")) ? CiProvider.GENERIC : CiProvider.LOCAL;
        return new CiEnvironment(fallback, Optional.empty(), Optional.empty());
    }

    private static CiEnvironment of(CiProvider provider, Map<String, String> env, String number, String... branches) {
        Optional<String> branch = Optional.empty();
        for (String name : branches) {
            if (branch.isEmpty() && name != null) {
                branch = value(env, name).filter(b -> !b.startsWith("refs/") || b.startsWith("refs/heads/"))
                        .map(b -> b.startsWith("refs/heads/") ? b.substring("refs/heads/".length()) : b);
            }
        }
        return new CiEnvironment(provider, value(env, number), branch);
    }

    private static Optional<String> value(Map<String, String> env, String name) {
        return Optional.ofNullable(env.get(name)).filter(v -> !v.isBlank());
    }

    private static boolean isTrue(Map<String, String> env, String name) {
        return "true".equalsIgnoreCase(env.get(name));
    }
}
