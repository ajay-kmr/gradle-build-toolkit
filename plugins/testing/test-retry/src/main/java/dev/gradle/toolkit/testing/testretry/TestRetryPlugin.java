package dev.gradle.toolkit.testing.testretry;

import dev.gradle.toolkit.cicd.cidetection.CiEnvironmentSource;
import dev.gradle.toolkit.environmentutils.CiEnvironment;
import dev.gradle.toolkit.pluginsupport.Prerequisites;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.testing.Test;
import org.gradle.testretry.TestRetryTaskExtension;

/**
 * Retries failed tests, by default only in CI.
 */
public final class TestRetryPlugin implements Plugin<Project> {
    private static final int CI_RETRIES = 2;

    @Override
    public void apply(Project project) {
        // Not only the Java plugins add test tasks.
        Prerequisites.warnUnless(project, "test-retry", "has no effect", "it has no test tasks. Apply a Java plugin",
                () -> !project.getTasks().withType(Test.class).getNames().isEmpty());
        Provider<Boolean> ci = CiEnvironmentSource.detect(project.getProviders()).map(CiEnvironment::isCi);
        TestRetryExtension extension =
                project.getExtensions().create("testRetries", TestRetryExtension.class);
        extension.getMaxRetries().convention(ci.map(inCi -> inCi ? CI_RETRIES : 0));
        extension.getMaxFailures().convention(20);
        extension.getFailOnPassedAfterRetry().convention(false);
        project.getPluginManager().apply(org.gradle.testretry.TestRetryPlugin.class);
        project.getTasks().withType(Test.class).configureEach(test -> {
            TestRetryTaskExtension retry = test.getExtensions().getByType(TestRetryTaskExtension.class);
            retry.getMaxRetries().set(extension.getMaxRetries());
            retry.getMaxFailures().set(extension.getMaxFailures());
            retry.getFailOnPassedAfterRetry().set(extension.getFailOnPassedAfterRetry());
        });
    }
}
