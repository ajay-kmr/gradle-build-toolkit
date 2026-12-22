package dev.gradle.toolkit.security.buildprovenance;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;

/**
 * Configures provenance.
 */
public abstract class BuildProvenanceExtension {
    /**
     * The files to describe. By default, the output of every archive task.
     */
    public abstract ConfigurableFileCollection getArtifacts();

    /**
     * A URI that identifies what ran the build.
     */
    public abstract Property<String> getBuilderId();

    /**
     * A directory inside the source repository.
     */
    public abstract DirectoryProperty getRepositoryDirectory();

    /**
     * The file to write.
     */
    public abstract RegularFileProperty getOutputFile();
}
