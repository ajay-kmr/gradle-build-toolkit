# Tasks

## 1. Server

- [x] 1.1 Add the module `plugins/build/openapi-generation` and the generator to the version catalog; verify that
  `printModuleInventory` lists it
- [x] 1.2 Generate servers into the main source set; verify with a TestKit test that a controller implements the
  interface, the application answers a request, and the configuration cache is reused
- [x] 1.3 Verify with tests that an added operation fails compilation, a removed model disappears, and a changed
  referenced file generates again
- [x] 1.4 Write the README with configuration, tasks, needed dependencies and limits; verify its server example in a test

## 2. Client

- [x] 2.1 Generate clients; verify with a test that a generated client calls a generated server and reads its answer
- [x] 2.2 Verify with a test that a server and a client compile in one project, and that a shared base package fails
- [x] 2.3 Add the client to the README; verify its example in a test

## 3. Checks and failures

- [x] 3.1 Leave generated code out of Checkstyle, PMD, SpotBugs and coverage; verify with a test that `check` passes with
  `spring-boot-service-application`, and still fails for a violation in own code
- [x] 3.2 Report a missing or invalid document and a missing base package, and warn when there is nothing to generate;
  verify each message with a test
- [x] 3.3 Document in the README which packages the checks leave out; verify against the test of 3.1

## 4. Catalog

- [x] 4.1 Add the plugin to `docs/plugin-catalog.md`, the module counts and `CHANGELOG.md`, and describe there how an
  OpenSpec change leads to an OpenAPI document; verify that the count matches `printModuleInventory`

## 5. Verification

- [x] 5.1 Run `./gradlew build` and `openspec validate --all --strict`; verify that both pass

## Workflow follow-up

- Archive `spring-boot-service-library` before this change, because both change the number of catalog modules.
