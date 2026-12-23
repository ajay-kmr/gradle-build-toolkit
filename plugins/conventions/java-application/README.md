# java-application

The standard setup for a Java application.

- **Plugin ID:** `dev.gradle.toolkit.java-application` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Composite convention plugin
- **Builds on:** Gradle `application`; test-conventions, test-coverage, code-quality, build-reproducibility,
  task-aliases
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.java-application'
}

repositories {
    mavenCentral()
}

application {
    mainClass = 'com.example.Main'
}

testCoverage {
    minimumLineCoverage = 0.80
}
```

## Limits and prerequisites

- It applies Gradle's `application` plugin and the toolkit plugins listed above. Configure each with its own extension,
  described in its README.
- A repository with JUnit, JaCoCo, Checkstyle and PMD is needed, such as `mavenCentral()`.
- Define your own names for tasks in the `taskAliases` block; see [task-aliases](../../build/task-aliases/README.md).
- It sets no toolchain. Set `java.toolchain` yourself.
- `application-local.yml`, `application-local.yaml` and `application-local.properties` are left out of
  every archive, since they often hold passwords. They stay in `build/resources`, so running and testing still use them.
  An archive that was built before still has them: rebuild it. To pack them for your own machine, build with
  `-PincludeLocalConfiguration=true`; the build then warns, and the archive must not be shared.
