package dev.gradle.toolkit.cicd.cidetection;

import dev.gradle.toolkit.environmentutils.CiEnvironment;
import dev.gradle.toolkit.environmentutils.CiProvider;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;

import javax.inject.Inject;

/**
 * Read-only facts about the CI environment.
 */
public abstract class CiDetectionExtension {
    private final Provider<CiEnvironment> environment;

    /**
     * Called by Gradle.
     */
    @Inject
    public CiDetectionExtension(ProviderFactory providers) {
        environment = CiEnvironmentSource.detect(providers);
    }

    /**
     * Returns whether the build runs in CI.
     */
    public Provider<Boolean> getCi() {
        return environment.map(CiEnvironment::isCi);
    }

    /**
     * Returns the CI system, or {@code LOCAL}.
     */
    public Provider<CiProvider> getProvider() {
        return environment.map(CiEnvironment::provider);
    }

    /**
     * Returns the build number; absent if unknown.
     */
    public Provider<String> getBuildNumber() {
        return environment.map(value -> value.buildNumber().orElse(null));
    }

    /**
     * Returns the branch; absent if unknown.
     */
    public Provider<String> getBranch() {
        return environment.map(value -> value.branch().orElse(null));
    }
}
