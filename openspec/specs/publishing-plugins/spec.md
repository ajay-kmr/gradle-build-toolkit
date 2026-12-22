# publishing-plugins Specification

## Purpose

Define publication of Maven, generic, container and Helm artifacts.

## Requirements

### Requirement: Maven publishing

The `maven-publishing` plugin SHALL publish the project's software component with sources, to a repository whose URL and
credentials come from configuration.

#### Scenario: No repository configured

- **WHEN** no URL is configured
- **THEN** `publishToMavenLocal` still works and no remote repository is added.

### Requirement: Publication metadata

The `maven-publishing` plugin SHALL fill in the POM's name, description, URL, licence, developers and source control
from its configuration, omit details without a value, and publish a Javadoc JAR unless turned off. Shared values SHALL
be settable as Gradle properties.

#### Scenario: Licence shared by all modules

- **WHEN** `pomLicenseName` is set in `gradle.properties`
- **THEN** the POM of every module that applies the plugin names that licence.

#### Scenario: No licence configured

- **WHEN** no licence is configured
- **THEN** the POM contains no licence element.

### Requirement: Artifact publishing

The `artifact-publishing` plugin SHALL publish configured extra files as Maven artifacts with explicit classifiers.

#### Scenario: Two files with one classifier

- **WHEN** two files share a classifier and extension
- **THEN** configuration fails naming both.

### Requirement: Container publishing

The `container-publishing` plugin SHALL push configured image tags through an explicit task that requires opt-in.

#### Scenario: Not opted in

- **WHEN** the push task runs without opt-in
- **THEN** nothing is pushed and the failure states how to opt in.

### Requirement: Helm publishing

The `helm-publishing` plugin SHALL lint and package a chart with the Helm executable, and push to an OCI registry only
with opt-in.

#### Scenario: Package only

- **WHEN** a consumer runs the package task
- **THEN** a chart archive is produced and nothing is pushed.

#### Scenario: Chart with a dependency

- **WHEN** `Chart.yaml` declares a dependency on another chart
- **THEN** the packaged chart contains that dependency.

#### Scenario: Broken template

- **WHEN** a template cannot be parsed
- **THEN** the build fails and shows the file and line that Helm reports.
