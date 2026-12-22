# build-metadata

Describes a project, its build, its artifacts and its deployment in JSON files.

- **Plugin ID:** `dev.gradle.toolkit.build-metadata` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** metadata-utils, json-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.build-metadata'
}

// ./gradlew generateDeploymentMetadata -PdeploymentEnvironment=prod
buildMetadata {
    attributes = [owner: 'payments-team']
    deployment {
        attributes = [region: 'eu-west-1']
    }
}
```

## Configuration

In the `buildMetadata` block:

| Property                 | Type                    | Default                          | Meaning                                                                  |
|--------------------------|-------------------------|----------------------------------|--------------------------------------------------------------------------|
| `attributes`             | Map of String to String | empty                            | Entries for the project, build and deployment files                      |
| `outputDirectory`        | Directory               | `build/metadata`                 | Where the files are written                                              |
| `build.includeTime`      | Boolean                 | `false`                          | Whether to record the build time; the file then changes with every build |
| `build.attributes`       | Map of String to String | empty                            | Entries for the build file only                                          |
| `deployment.environment` | String                  | `deploymentEnvironment` property | Target environment; required for the deployment file                     |
| `deployment.attributes`  | Map of String to String | empty                            | Entries for the deployment file only                                     |
| `artifacts.files`        | File collection         | output of every archive task     | Files to describe                                                        |

## Tasks

| Task                         | What it does                                                                    |
|------------------------------|---------------------------------------------------------------------------------|
| `generateProjectMetadata`    | Writes `project.json`: group, name, version and description                     |
| `generateBuildInfo`          | Writes `build.json`: group, name, version, Gradle and Java                      |
| `generateDeploymentMetadata` | Writes `deployment.json`: group, name, version and environment                  |
| `generateArtifactMetadata`   | Builds the archives and writes `artifacts.json`: name, size and SHA-256 of each |

## Limits and prerequisites

- Each task runs only when asked for. None is part of `build`.
- Entries for one file replace shared entries with the same name.
- The Java details describe the JVM that runs Gradle, not the toolchain.
- The deployment file only describes a deployment for other tools. Nothing is ever deployed.
- With the `application` plugin, the archives include the distributions. Use `artifacts { files.setFrom(...) }` to limit
  them.
- Spring Boot has its own build information, which this plugin does not configure.
