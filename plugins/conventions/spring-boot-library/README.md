# spring-boot-library

The standard setup for a library used by Spring Boot applications.

- **Plugin ID:** `dev.gradle.toolkit.spring-boot-library` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Composite convention plugin
- **Builds on:** java-library, Spring Boot dependency versions
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.spring-boot-library'
}

repositories {
    mavenCentral()
}

dependencies {
    implementation 'org.springframework:spring-context'
}
```

## Limits and prerequisites

- It applies `java-library` and the dependency versions of Spring Boot 4.2.1, but not the Spring Boot plugin, so no
  executable JAR is built.
- `docker-conventions` and `container-publishing` build no image for it.
- The JUnit version is the one Spring Boot manages, not the default of `test-conventions`. To use another, set
  `testConventions { junitVersion = '...' }`; a version older than Spring Boot's has no effect.
- Declare Spring dependencies without a version. The published POM imports the Spring Boot versions, so consumers get
  them too.
