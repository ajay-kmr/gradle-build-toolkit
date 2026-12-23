# Proposal

## Why

Developers keep passwords and API keys in `application-local.yml`. Git ignores the file, but Gradle packs it with the
other resources, so whoever gets the JAR gets the passwords.

## What Changes

- `application-local.yml`, `application-local.yaml` and `application-local.properties` are left out of every archive and
  container image that the toolkit's plugins build or publish.
- They stay in the resources directory, so `bootRun` and tests work as before.
- The Gradle property `includeLocalConfiguration` packs them if it is `true`. The default is `false`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `convention-plugins`: archives of the Java and Spring Boot conventions have no local configuration.
- `publishing-plugins`: neither do archives with `maven-publishing` and images of `container-publishing`.
- `container-plugins`: nor do images of `docker-conventions`.

## Impact

An executable JAR started with the profile `local` no longer finds the file in itself. It needs
`--spring.config.additional-location` or a build with `includeLocalConfiguration`. Archives built earlier still have the file.
