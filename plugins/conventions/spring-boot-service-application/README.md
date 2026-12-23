# spring-boot-service-application

The standard setup for the application of a Spring Boot service. A repository can set every value itself; what it does
not set comes from this plugin.

- **Plugin ID:** `dev.gradle.toolkit.spring-boot-service-application` (the prefix is `toolkitGroup` in
  `gradle.properties`)
- **Module type:** Composite convention plugin
- **Builds on:** spring-boot-application, static-analysis
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.spring-boot-service-application'
}

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter'
    testImplementation 'org.springframework.boot:spring-boot-starter-test'
}
```

## What it sets

- A Java toolchain, UTF-8 sources and the compiler option `-parameters`.
- `Implementation-Title` and `Implementation-Version` in the manifest of every JAR.
- For every test task: the heap size, a heap dump in the build directory when memory runs out, the size of Spring's
  context cache, time zone UTC and UTF-8.
- The `test` task runs the classes that Maven Surefire runs: `Test*`, `*Test`, `*Tests` and `*TestCase`.
- Checkstyle, PMD and SpotBugs analyze the main source set only.
- `fastTest`, `mediumTest`, `slowTest` and `verySlowTest` run the tests by their speed tag; see
  [Tests by speed](../spring-boot-service-library/README.md#tests-by-speed).

## Configuration

The Gradle properties, the `springBootService` block, the rule files in `config/quality` and the
`spotbugsExcludeFilter` task are those of
[`spring-boot-service-library`](../spring-boot-service-library/README.md#configuration). A value is taken from the
first of these that has it: the build script, the repository's `gradle.properties`, the plugin.

## Limits and prerequisites

- It applies `spring-boot-application`, so its limits apply. The executable JAR gets the manifest title and version
  too.
- A JDK of `javaVersion` must be installed, or the build must be able to download one.
- It adds neither `integration-test` nor `dependency-security`. Apply them next to it if the application needs them.
