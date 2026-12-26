# Proposal

## Why

Services and their clients write request classes, response classes and endpoints by hand, so they drift from the agreed
API. An OpenAPI document, written from the OpenSpec requirements, can be the one contract that both sides are generated
from.

## What Changes

- New plugin `openapi-generation`. It generates Java code for Spring Boot 4 from OpenAPI documents in the repository:
  - **server**: interfaces that the project's controllers implement, and the models;
  - **client**: Spring HTTP interfaces with their configuration, and the models.
- A project can have any number of servers and clients.
- The code is generated in the build directory and compiled with the project. It is not committed.
- The toolkit's quality and coverage checks leave the generated code out.
- The catalog has 59 plugin modules.

The plugin reads OpenAPI documents, not the Markdown of OpenSpec. Requirements in prose do not define paths, types and
status codes exactly enough to generate the same code each time. A person or an AI agent writes the OpenAPI document
as part of an OpenSpec change; the build needs no AI.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `build-plugins`: generates server and client code from OpenAPI documents.
- `plugin-catalog`: 59 modules.

## Impact

- **Code:** a new module `plugins/build/openapi-generation`. `license-header` leaves out
  `build/generated`.
- **Dependencies:** the OpenAPI Generator Gradle plugin, for consumers of the new plugin only.
- **Consumers:** none until they apply it. Moving `data-extraction-service` to generated code is a separate change.
