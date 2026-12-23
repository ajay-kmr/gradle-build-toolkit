# java-library

The standard setup for a published Java library.

- **Plugin ID:** `dev.gradle.toolkit.java-library` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Composite convention plugin
- **Builds on:** Gradle `java-library`; test-conventions, test-coverage, code-quality, build-reproducibility,
  maven-publishing, task-aliases
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.java-library'
}

group = 'com.example'
version = '1.0.0'

repositories {
    mavenCentral()
}

mavenPublishing {
    repositoryUrl = 'https://repo.example.com/releases'
}
```

## Limits and prerequisites

- It applies Gradle's `java-library` plugin and the toolkit plugins listed above. Configure each with its own extension,
  described in its README.
- A repository with JUnit, JaCoCo, Checkstyle and PMD is needed, such as `mavenCentral()`.
- Define your own names for tasks in the `taskAliases` block; see [task-aliases](../../build/task-aliases/README.md).
- Without `repositoryUrl`, `publish` succeeds but uploads nothing.
- It sets no toolchain. Set `java.toolchain` yourself.
- `application-local.yml`, `application-local.yaml` and `application-local.properties` are left out of
  every archive, since they often hold passwords. They stay in `build/resources`, so running and testing still use them.
  An archive that was built before still has them: rebuild it. To pack them for your own machine, build with
  `-PincludeLocalConfiguration=true`; the build then warns, and the archive must not be shared.
