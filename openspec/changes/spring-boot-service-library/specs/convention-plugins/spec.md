# Spec Delta

## ADDED Requirements

### Requirement: Spring Boot service library convention

The `spring-boot-service-library` plugin SHALL compose `spring-boot-library` and `static-analysis` with a Java
toolchain, UTF-8, `-parameters`, JAR manifest title and version, test JVM settings and analysis of the main source set
only. Each setting SHALL come from the build script if set there, else from the Gradle property of the repository, else
from the plugin. Each rule file SHALL be the one in the repository's `config/quality` directory if it exists, else a
bundled one.

#### Scenario: Repository without values

- **WHEN** a consumer applies it and sets no property and has no rule file
- **THEN** the build uses the plugin's defaults and the bundled rules and SpotBugs filter.

#### Scenario: Gradle property

- **WHEN** the repository's `gradle.properties` sets `testHeap`
- **THEN** the test tasks use that heap size.

#### Scenario: Build script

- **WHEN** both `gradle.properties` and the build script set a value
- **THEN** the value of the build script is used.

#### Scenario: Rule file of the repository

- **WHEN** `config/quality/checkstyle.xml`, `pmd-ruleset.xml` or `spotbugs-exclude.xml` exists
- **THEN** the tool uses it instead of the bundled file.

#### Scenario: Forced version

- **WHEN** `forcedVersions` names a version of a dependency that Spring Boot manages
- **THEN** the classpaths resolve to the named version.

### Requirement: Spring Boot service application convention

The `spring-boot-service-application` plugin SHALL compose `spring-boot-application` and `static-analysis` with the
settings, Gradle properties and rule files of `spring-boot-service-library`, with the same order of values.

#### Scenario: Build the application

- **WHEN** a consumer applies it and runs `build`
- **THEN** an executable JAR is built with the plugin's defaults and the bundled SpotBugs filter.

#### Scenario: Values of the repository

- **WHEN** the repository sets a Gradle property or has a rule file in `config/quality`
- **THEN** the build uses it instead of the default.
