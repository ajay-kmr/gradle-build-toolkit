package dev.gradle.toolkit.security.artifactsigning;

import org.gradle.api.provider.Property;

/**
 * Configures signing.
 */
public abstract class ArtifactSigningExtension {
    /**
     * Whether to sign publications.
     */
    public abstract Property<Boolean> getEnabled();

    /**
     * Whether to sign with the {@code gpg} command and its key ring instead of a key from a property.
     */
    public abstract Property<Boolean> getUseGpgCommand();

    /**
     * The ASCII-armored private key.
     */
    public abstract Property<String> getKey();

    /**
     * The password of the key.
     */
    public abstract Property<String> getPassword();
}
