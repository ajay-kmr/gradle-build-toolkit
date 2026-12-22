# Spec Delta

## MODIFIED Requirements

### Requirement: Artifact signing

The `artifact-signing` plugin SHALL sign publications only when the consumer opts in, with keys supplied through the
environment or Gradle properties. Enabling it in a project without a publishing plugin SHALL be an error.

#### Scenario: Opted in without a key

- **WHEN** signing is enabled and no key is available
- **THEN** the build fails naming the expected properties.

#### Scenario: Nothing to sign

- **WHEN** signing is enabled in a project without a publishing plugin
- **THEN** the build fails and names the plugin to apply.
