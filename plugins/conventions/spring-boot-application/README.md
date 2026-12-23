# spring-boot-application

The standard setup for a Spring Boot application.

- **Plugin ID:** `dev.gradle.toolkit.spring-boot-application` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Composite convention plugin
- **Builds on:** java-application, Spring Boot Gradle plugin
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.spring-boot-application'
}

repositories {
    mavenCentral()
}

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter'
    testImplementation 'org.springframework.boot:spring-boot-starter-test'
}
```

## Limits and prerequisites

- It applies `java-application` and the Spring Boot plugin, version 4.2.1. Its Spring Boot version decides the managed
  dependency versions.
- Declare Spring Boot starters without a version. Managed versions apply to `implementation`, `annotationProcessor`,
  `developmentOnly` and everything that extends them.
- The executable JAR is `build/libs/<name>-<version>.jar`.
- The JUnit version is the one Spring Boot manages, not the default of `test-conventions`. To use another, set
  `testConventions { junitVersion = '...' }`; a version older than Spring Boot's has no effect.
- `application-local.yml` and the like are not packed; see [java-application](../java-application/README.md). `bootRun`
  still uses them with the profile `local`: `./gradlew bootRun --args='--spring.profiles.active=local'`. An executable JAR
  needs them from outside, for example with `--spring.config.additional-location=file:src/main/resources/`, or has to be
  built with `-PincludeLocalConfiguration=true`.
