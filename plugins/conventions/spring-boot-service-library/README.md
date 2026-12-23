# spring-boot-service-library

The standard setup for a library of a Spring Boot service. A repository can set every value itself; what it does not
set comes from this plugin.

- **Plugin ID:** `dev.gradle.toolkit.spring-boot-service-library` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Composite convention plugin
- **Builds on:** spring-boot-library, static-analysis
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.spring-boot-service-library'
}

dependencies {
    implementation 'org.springframework:spring-context'
}
```

## What it sets

- A Java toolchain, UTF-8 sources and the compiler option `-parameters`.
- `Implementation-Title` and `Implementation-Version` in the manifest of every JAR.
- For every test task: the heap size, a heap dump in the build directory when memory runs out, the size of Spring's
  context cache, time zone UTC and UTF-8.
- The `test` task runs the classes that Maven Surefire runs: `Test*`, `*Test`, `*Tests` and `*TestCase`.
- Checkstyle, PMD and SpotBugs analyze the main source set only.

## Configuration

A value is taken from the first of these that has it: the build script, the repository's `gradle.properties`, the
plugin.

| Gradle property       | In the build script                 | Plugin default                   | Meaning                                                     |
|-----------------------|-------------------------------------|----------------------------------|-------------------------------------------------------------|
| `javaVersion`         | `springBootService.javaVersion`     | `21`                             | Java version to compile, test and run with                  |
| `testHeap`            | `springBootService.testHeap`        | `1g`                             | Largest heap of a test process                              |
| `testMaxParallelForks` | `testConventions.maxParallelForks` | that of `test-conventions`       | Test processes at once; each has its own `testHeap`         |
| `testJunitParallel`   | `testConventions.junitParallel`     | that of `test-conventions`       | JUnit Jupiter threads in each test process                  |
| `testContextCache`    | `springBootService.testContextCache` | `32`                            | Spring application contexts that the tests keep in memory   |
| `forcedVersions`      | `springBootService.forcedVersions`  | none                             | Versions to use whatever Spring Boot manages, see below     |
| `analyzeMainOnly`     | `springBootService.analyzeMainOnly` | `true`                           | Whether to skip the analysis of tests and other source sets |
|                       | `springBootService.testIncludes`    | the Surefire patterns            | Class files that the `test` task runs                       |
| `checkstyleVersion`   | `codeQuality.checkstyleVersion`     | that of `code-quality`           | Checkstyle version                                          |
| `pmdVersion`          | `codeQuality.pmdVersion`            | that of `code-quality`           | PMD version                                                 |
| `spotbugsVersion`     | `staticAnalysis.spotbugsVersion`    | that of `static-analysis`        | SpotBugs version                                            |
| `spotbugsReportLevel` | `staticAnalysis.reportLevel`        | that of `static-analysis`        | Least confidence that SpotBugs reports                      |

```properties
# gradle.properties
testHeap=3g
forcedVersions=org.yaml:snakeyaml:2.2,com.h2database:h2:2.3.232
```

`forcedVersions` is a comma-separated list of `group:name:version`. It applies to every configuration whose name ends
with `Classpath`.

### Rule files

A rule file in the repository's `config/quality` directory is used if it exists. Otherwise the bundled one is used.

| File in `config/quality` | In the build script            | Otherwise                           |
|--------------------------|--------------------------------|-------------------------------------|
| `checkstyle.xml`         | `codeQuality.checkstyleConfig` | the rules bundled in `code-quality` |
| `pmd-ruleset.xml`        | `codeQuality.pmdRuleSet`       | the rules bundled in `code-quality` |
| `spotbugs-exclude.xml`   | `staticAnalysis.excludeFilter` | the filter bundled in this plugin   |

The bundled SpotBugs filter excludes `EI_EXPOSE_REP` and `EI_EXPOSE_REP2`.

## Tasks

| Task                    | Purpose                                                                                      |
|-------------------------|----------------------------------------------------------------------------------------------|
| `spotbugsExcludeFilter` | Copies the SpotBugs filter in use to `build/spring-boot-service/spotbugs-exclude.xml`        |
| `fastTest`              | Runs the test classes without a speed tag                                                    |
| `mediumTest`            | Runs the test classes with `@Tag("medium")`                                                  |
| `slowTest`              | Runs the test classes with `@Tag("slow")`                                                    |
| `verySlowTest`          | Runs the test classes with `@Tag("very-slow")`                                               |

### Tests by speed

Tag a test class by the time it takes, setup included:

| Time of the class  | Tag                 | Command                  |
|--------------------|---------------------|--------------------------|
| less than 1 second | none                | `./gradlew fastTest`     |
| 1 to 5 seconds     | `@Tag("medium")`    | `./gradlew mediumTest`   |
| 5 to 30 seconds    | `@Tag("slow")`      | `./gradlew slowTest`     |
| 30 seconds or more | `@Tag("very-slow")` | `./gradlew verySlowTest` |

```bash
./gradlew fastTest mediumTest   # several speeds
./gradlew test                  # all tests, whatever their tag
```

A class with several of these tags, for example an inherited one, runs in the task of the slowest. `check` and `build`
run `test`, not these tasks. The coverage report covers `test` only.

## Limits and prerequisites

- The Gradle properties are read where Gradle reads them: the repository's `gradle.properties`, the user's, and `-P`
  on the command line.
- A JDK of `javaVersion` must be installed, or the build must be able to download one.
- With `analyzeMainOnly`, the tasks for other source sets exist but are skipped.
- It is for libraries. An application applies
  [`spring-boot-service-application`](../spring-boot-service-application/README.md).
