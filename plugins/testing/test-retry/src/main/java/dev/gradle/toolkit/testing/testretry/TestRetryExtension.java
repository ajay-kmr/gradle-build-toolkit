package dev.gradle.toolkit.testing.testretry;

import org.gradle.api.provider.Property;

/**
 * Configures retries for every test task.
 */
public abstract class TestRetryExtension {
    /**
     * How often to retry a failed test.
     */
    public abstract Property<Integer> getMaxRetries();

    /**
     * Stop retrying once this many tests have failed, because the cause is then rarely a flaky test.
     */
    public abstract Property<Integer> getMaxFailures();

    /**
     * Whether a test that passes only after a retry still fails the build.
     */
    public abstract Property<Boolean> getFailOnPassedAfterRetry();
}
