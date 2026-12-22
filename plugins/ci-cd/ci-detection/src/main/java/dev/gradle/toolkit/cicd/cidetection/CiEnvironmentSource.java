package dev.gradle.toolkit.cicd.cidetection;

import dev.gradle.toolkit.environmentutils.CiEnvironment;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.provider.ValueSource;
import org.gradle.api.provider.ValueSourceParameters;

import java.util.Map;
import java.util.TreeMap;

/**
 * Reads only the variables that identify a CI system, so that the configuration cache tracks them.
 */
public abstract class CiEnvironmentSource implements ValueSource<Map<String, String>, ValueSourceParameters.None> {
    /**
     * Returns the detected environment. Other plugins can use this without applying the plugin.
     */
    public static Provider<CiEnvironment> detect(ProviderFactory providers) {
        return providers.of(CiEnvironmentSource.class, spec -> {
        }).map(CiEnvironment::detect);
    }

    @Override
    public Map<String, String> obtain() {
        Map<String, String> result = new TreeMap<>();
        for (String name : CiEnvironment.VARIABLES) {
            String value = System.getenv(name);
            if (value != null) {
                result.put(name, value);
            }
        }
        return result;
    }
}
