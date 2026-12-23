# container-publishing

Builds and pushes a container image with Jib.

- **Plugin ID:** `dev.gradle.toolkit.container-publishing` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Jib
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'application'
    id 'dev.gradle.toolkit.container-publishing'
}

containerPublishing {
    image = 'registry.example.com/team/app'
    allowPush = providers.environmentVariable('CI').present
}
```

## Configuration

In the `containerPublishing` block:

| Property    | Type          | Default                                                                                                      | Meaning                                     |
|-------------|---------------|--------------------------------------------------------------------------------------------------------------|---------------------------------------------|
| `image`     | String        | required                                                                                                     | Image name with its registry, without a tag |
| `tags`      | Set of String | project version, with `+` replaced by `-`                                                                    | Tags to push                                |
| `baseImage` | String        | `eclipse-temurin:<version>-jre` with the project's Java toolchain version, or else the Java that runs Gradle | Base image                                  |
| `user`      | String        | `10001:10001`                                                                                                | User and group that the container runs as   |
| `allowPush` | Boolean       | `false`                                                                                                      | Whether images may be pushed                |
| `username`  | String        | `CONTAINER_REGISTRY_USERNAME` variable                                                                       | Registry user name                          |
| `password`  | String        | `CONTAINER_REGISTRY_PASSWORD` variable                                                                       | Registry password                           |

## Tasks

| Task               | What it does                   |
|--------------------|--------------------------------|
| `publishContainer` | Builds the image and pushes it |

## Limits and prerequisites

- **Configuration cache exception:** Jib cannot support it. Running the task discards the cache entry; other builds are
  unaffected, and the task is not part of `build`.
- No Docker daemon is needed. It takes effect when a Java plugin is applied. Without one, the build shows a warning.
- Spring Boot projects get an image only if they are applications: without an enabled `bootJar`, and with the
  `spring-boot-library` convention, `publishContainer` pushes nothing, and Jib's own tasks are skipped too.
  Jib itself does not need `bootJar`, so do not disable it to save time in a project that needs an image.
- Jib also pushes the tag `latest` unless `image` includes a tag.
- Without user name and password, Jib uses the credentials of your Docker configuration. Further options are in the
  `jib` block.
- Verified against a stand-in registry, not a real one.
- `application-local.yml`, `application-local.yaml` and `application-local.properties` are left out of
  the image, since they often hold passwords. This also holds for files in `src/main/jib` and from other Jib extensions.
  `-PincludeLocalConfiguration=true` packs them; never push such an image.
