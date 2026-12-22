package dev.gradle.toolkit.build.buildcache;

import dev.gradle.toolkit.cicd.cidetection.CiEnvironmentSource;
import dev.gradle.toolkit.environmentutils.CiEnvironment;
import org.gradle.api.Plugin;
import org.gradle.api.initialization.Settings;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.caching.http.HttpBuildCache;

/**
 * Configures the local and remote build cache. Apply it in the settings script.
 */
public final class BuildCachePlugin implements Plugin<Settings> {
    @Override
    public void apply(Settings settings) {
        ProviderFactory providers = settings.getProviders();
        BuildCacheExtension extension =
                settings.getExtensions().create("toolkitBuildCache", BuildCacheExtension.class);
        extension.getLocalEnabled().convention(true);
        extension.getRemoteUrl().convention(providers.gradleProperty("buildCacheUrl"));
        extension.getPushFromCi().convention(false);
        extension.getUsername().convention(providers.environmentVariable("BUILD_CACHE_USERNAME"));
        extension.getPassword().convention(providers.environmentVariable("BUILD_CACHE_PASSWORD"));
        settings.getGradle().settingsEvaluated(evaluated -> configure(evaluated, extension));
    }

    private static void configure(Settings settings, BuildCacheExtension extension) {
        settings.getBuildCache().local(local -> {
            local.setEnabled(extension.getLocalEnabled().get());
            if (extension.getLocalDirectory().isPresent()) {
                local.setDirectory(extension.getLocalDirectory().get().getAsFile());
            }
        });
        if (!extension.getRemoteUrl().isPresent()) {
            return;
        }
        boolean push = extension.getPushFromCi().get()
                && CiEnvironmentSource.detect(settings.getProviders()).map(CiEnvironment::isCi).get();
        settings.getBuildCache().remote(HttpBuildCache.class, remote -> {
            remote.setUrl(extension.getRemoteUrl().get());
            remote.setPush(push);
            if (extension.getUsername().isPresent() && extension.getPassword().isPresent()) {
                remote.credentials(credentials -> {
                    credentials.setUsername(extension.getUsername().get());
                    credentials.setPassword(extension.getPassword().get());
                });
            }
        });
    }
}
