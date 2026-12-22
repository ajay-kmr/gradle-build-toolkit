# Spec Delta

## ADDED Requirements

### Requirement: Missing prerequisite plugins

A plugin that builds on another plugin SHALL work in whichever order the two are applied. It SHALL apply the other
plugin itself, or warn or fail if the project is configured without it. The message SHALL name the plugin, the project
and the correction.

#### Scenario: Applied before its prerequisite

- **WHEN** a consumer applies `code-quality` before the Java plugin
- **THEN** it works as if applied after it, without a warning.

#### Scenario: Prerequisite never applied

- **WHEN** a consumer applies `code-quality` in a project without a Java plugin
- **THEN** the build warns that the plugin has no effect in that project.
