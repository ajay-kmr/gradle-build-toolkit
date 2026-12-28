# Spec Delta

## ADDED Requirements

### Requirement: Local services

The `local-services` plugin SHALL provide tasks that start, stop and show the configured services of a project on this
machine, all together or one by one. It SHALL stop only services that its own start tasks started.

#### Scenario: One of several is stopped

- **WHEN** all services run and the stop task of one is called from another process
- **THEN** that one ends and is not started again, and the others go on.

#### Scenario: Started in another way

- **WHEN** a program that these tasks did not start listens on the port of a service
- **THEN** the status shows it, and the stop task of the service fails without ending it.

#### Scenario: Missing prerequisite

- **WHEN** a required file of a service is missing
- **THEN** the failure names the file and the remedy; if the service is optional, the others start without it.

#### Scenario: Secret in the environment

- **WHEN** a service has a secret in its environment
- **THEN** it appears neither in messages nor in the arguments of a process.
