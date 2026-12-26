# Spec Delta

## ADDED Requirements

### Requirement: OpenAPI server generation

The `openapi-generation` plugin SHALL generate, for each configured server, Java interfaces with the operations of its
OpenAPI document and the models they use. The code SHALL compile in a Spring Boot 4 project and SHALL NOT include
controller implementations.

#### Scenario: Implement a generated interface

- **WHEN** a controller implements the generated interface of a server
- **THEN** the application answers requests at the paths, and with the JSON, that the document defines.

#### Scenario: Controller does not follow the contract

- **WHEN** an operation is added to the document and the controller does not implement it
- **THEN** compilation fails.

### Requirement: OpenAPI client generation

The `openapi-generation` plugin SHALL generate, for each configured client, Spring HTTP interfaces with the operations
of its OpenAPI document and the models they use. The consumer SHALL decide the server address and the authentication.

#### Scenario: Call a service

- **WHEN** an application calls an operation of a generated client
- **THEN** the request has the method, path and JSON that the document defines, and the response is read into the model.

### Requirement: Several OpenAPI documents

A project SHALL be able to generate any number of servers and clients, each in its own Java package.

#### Scenario: Server and client in one project

- **WHEN** a project configures a server from one document and a client from another
- **THEN** both are generated and compile together.

#### Scenario: Shared package

- **WHEN** two of them have the same base package
- **THEN** the build fails and names both.

### Requirement: Generated code is part of the build

Compiling the project SHALL generate the code first, in the build directory only. Generated code SHALL match the current
document.

#### Scenario: Compile after a checkout

- **WHEN** `compileJava` runs in a fresh checkout
- **THEN** the code is generated and compiled, and no file outside the build directory changes.

#### Scenario: Remove a model

- **WHEN** a model is removed from the document and the project is compiled again
- **THEN** its class no longer exists.

#### Scenario: Change a referenced file

- **WHEN** a local file that the document refers to changes
- **THEN** the code is generated again.

### Requirement: OpenAPI document problems

Generation SHALL fail if the document is missing or invalid, or if the base package is not set. The message SHALL name
the server or client and the document or property.

#### Scenario: Missing document

- **WHEN** the configured document does not exist
- **THEN** the build fails and names the server or client and the expected file.

#### Scenario: Invalid document

- **WHEN** the document is not valid OpenAPI
- **THEN** the build fails and lists the problems.

#### Scenario: Nothing to generate

- **WHEN** the plugin is applied without a server, a client or a Java plugin
- **THEN** the build warns that the plugin has no effect.

### Requirement: Checks leave out generated code

When toolkit plugins for code quality, static analysis, test coverage or license headers are applied, they SHALL leave out the code that
`openapi-generation` generates and SHALL still check the project's own code.

#### Scenario: Build a service with strict checks

- **WHEN** a project with `spring-boot-service-application` and a generated server runs `check`
- **THEN** no violation is reported for generated code
- **AND** a violation in the project's own code still fails the build.

#### Scenario: Library with only a generated client

- **WHEN** a library with `spring-boot-service-library` has no code of its own and runs `build`
- **THEN** the build passes and the JAR contains the client.
