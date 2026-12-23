package dev.gradle.toolkit.publishing.containerpublishing;

import com.google.cloud.tools.jib.api.buildplan.ContainerBuildPlan;
import com.google.cloud.tools.jib.api.buildplan.FileEntriesLayer;
import com.google.cloud.tools.jib.api.buildplan.FileEntry;
import com.google.cloud.tools.jib.api.buildplan.LayerObject;
import com.google.cloud.tools.jib.gradle.extension.GradleData;
import com.google.cloud.tools.jib.gradle.extension.JibGradlePluginExtension;
import com.google.cloud.tools.jib.plugins.extension.ExtensionLogger;
import dev.gradle.toolkit.pluginsupport.LocalConfiguration;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps local configuration files out of the image. Jib takes the resources from their directory and not from the JAR,
 * so what the JAR excludes would still get into the image. Jib finds this class as a service.
 */
public final class LocalConfigurationFilter implements JibGradlePluginExtension<Void> {
    @Override
    public Optional<Class<Void>> getExtraConfigType() {
        return Optional.empty();
    }

    @Override
    public ContainerBuildPlan extendContainerBuildPlan(ContainerBuildPlan plan, Map<String, String> properties,
                                                       Optional<Void> configuration, GradleData gradle,
                                                       ExtensionLogger logger) {
        List<LayerObject> layers = plan.getLayers().stream().map(LocalConfigurationFilter::filter).toList();
        return plan.toBuilder().setLayers(layers).build();
    }

    private static LayerObject filter(LayerObject layer) {
        if (!(layer instanceof FileEntriesLayer files)) {
            return layer;
        }
        List<FileEntry> kept = files.getEntries().stream().filter(entry -> !isLocal(entry)).toList();
        return files.toBuilder().setEntries(kept).build();
    }

    private static boolean isLocal(FileEntry entry) {
        String path = entry.getExtractionPath().toString();
        return LocalConfiguration.FILE_NAMES.contains(path.substring(path.lastIndexOf('/') + 1));
    }
}
