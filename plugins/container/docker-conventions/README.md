# docker-conventions

Builds a container image with Docker.

- **Plugin ID:** `dev.gradle.toolkit.docker-conventions` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Docker executable
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.spring-boot-application'
    id 'dev.gradle.toolkit.docker-conventions'
}

dockerConventions {
    imageName = 'team/app'
}
```

## Configuration

In the `dockerConventions` block:

| Property           | Type                    | Default                                                                                                      | Meaning                                        |
|--------------------|-------------------------|--------------------------------------------------------------------------------------------------------------|------------------------------------------------|
| `imageName`        | String                  | project name                                                                                                 | Image name without a tag                       |
| `tags`             | List of String          | project version, with `+` replaced by `-`                                                                    | Tags                                           |
| `labels`           | Map of String to String | OCI title and version                                                                                        | Image labels; add more with `labels.put(...)`  |
| `jar`              | File                    | `bootJar` with Spring Boot, else `jar`                                                                       | Executable JAR for the generated Dockerfile    |
| `baseImage`        | String                  | `eclipse-temurin:<version>-jre` with the project's Java toolchain version, or else the Java that runs Gradle | Base image for the generated Dockerfile        |
| `dockerfile`       | File                    | generated                                                                                                    | The project's own Dockerfile                   |
| `contextDirectory` | Directory               | project directory                                                                                            | Build context for the project's own Dockerfile |
| `executable`       | String                  | `docker`                                                                                                     | Name or path of the executable                 |
| `timeoutSeconds`   | Long                    | `1800`                                                                                                       | How long the build may take                    |

## Tasks

| Task          | What it does                                |
|---------------|---------------------------------------------|
| `dockerBuild` | Builds the image in the local Docker daemon |

## Limits and prerequisites

- Docker must be installed and its daemon running. Nothing is pushed.
- The generated Dockerfile needs a JAR that runs with `java -jar`, such as a Spring Boot JAR. A plain `jar` has neither
  a main class nor its dependencies.
- Spring Boot projects get an image only if they are applications: without an enabled `bootJar`, and with the
  `spring-boot-library` convention, `dockerBuild` is skipped and says so. It still runs with a `dockerfile` or
  `jar` that the project sets itself.
- To publish images without Docker, use `container-publishing`.
- `application-local.yml`, `application-local.yaml` and `application-local.properties` are left out of
  the JAR, since they often hold passwords. With a Dockerfile of your own, list them in `.dockerignore`: Docker copies
  what that file asks for. `-PincludeLocalConfiguration=true` packs them, for an image that stays on your machine.
