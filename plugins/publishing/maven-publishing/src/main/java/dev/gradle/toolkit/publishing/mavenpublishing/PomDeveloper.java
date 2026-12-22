package dev.gradle.toolkit.publishing.mavenpublishing;

import org.gradle.api.Named;
import org.gradle.api.provider.Property;

import javax.inject.Inject;

/**
 * A developer listed in the POM.
 */
public abstract class PomDeveloper implements Named {
    private final String id;

    /**
     * Called by Gradle.
     */
    @Inject
    public PomDeveloper(String id) {
        this.id = id;
    }

    /**
     * Returns the developer's ID.
     */
    @Override
    public String getName() {
        return id;
    }

    /**
     * The full name; the ID by default.
     */
    public abstract Property<String> getFullName();

    /**
     * The email address.
     */
    public abstract Property<String> getEmail();
}
