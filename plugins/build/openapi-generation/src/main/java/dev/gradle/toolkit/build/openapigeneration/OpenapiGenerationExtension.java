package dev.gradle.toolkit.build.openapigeneration;

import org.gradle.api.Action;
import org.gradle.api.NamedDomainObjectContainer;

/**
 * Configures the code to generate.
 */
public abstract class OpenapiGenerationExtension {
    /**
     * The APIs that this project offers.
     */
    public abstract NamedDomainObjectContainer<OpenapiCode> getServers();

    /**
     * The APIs that this project calls.
     */
    public abstract NamedDomainObjectContainer<OpenapiCode> getClients();

    /**
     * Configures the servers.
     */
    public void servers(Action<? super NamedDomainObjectContainer<OpenapiCode>> action) {
        action.execute(getServers());
    }

    /**
     * Configures the clients.
     */
    public void clients(Action<? super NamedDomainObjectContainer<OpenapiCode>> action) {
        action.execute(getClients());
    }
}
