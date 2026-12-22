# Tasks

## 1. Build foundation

- [x] 1.1 Add upstream plugin and tool versions, and the JUnit launcher, to `gradle/libs.versions.toml`; verify
  `./gradlew build` passes and no JUnit version is hardcoded in a build script
- [x] 1.2 Add `toolkit.library` and `toolkit.plugin` conventions to `build-logic` and use them in all 68 modules; verify
  `./gradlew build` passes and all 57 plugin descriptors are unchanged
- [x] 1.3 Add a shared TestKit fixture that runs a build twice and asserts configuration-cache reuse; verify it fails
  for a task that uses `Task.project`

## 2. Git slice

- [x] 2.1 Implement `git-utils` on JGit; verify unit tests cover non-repository, inaccessible, detached HEAD, shallow,
  untagged, worktree and subdirectory cases
- [x] 2.2 Implement `git-metadata`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 2.3 Review the pattern against `design.md` and correct the design before repeating it; verify
  `openspec validate --strict` passes

## 3. Remaining shared libraries

- [x] 3.1 Implement `validation-utils` with a documented API; verify unit tests cover normal, empty and error cases
- [x] 3.2 Implement `file-utils` with a documented API; verify unit tests cover normal, empty and error cases and path
  traversal
- [x] 3.3 Implement `properties-utils` with a documented API; verify unit tests cover normal, empty and error cases
- [x] 3.4 Implement `json-utils` with a documented API; verify unit tests cover normal, empty and error cases with line
  and column
- [x] 3.5 Implement `yaml-utils` with a documented API; verify unit tests cover normal, empty and error cases with line
  and column
- [x] 3.6 Implement `version-utils` with a documented API; verify unit tests cover normal, empty and error cases and
  SemVer precedence
- [x] 3.7 Implement `environment-utils` with a documented API; verify unit tests cover normal, empty and error cases for
  each CI provider
- [x] 3.8 Implement `metadata-utils` with a documented API; verify unit tests cover normal, empty and error cases
- [x] 3.9 Implement `process-utils` with a documented API; verify unit tests cover normal, empty and error cases,
  timeout and literal arguments
- [x] 3.10 Implement `archive-utils` with a documented API; verify unit tests cover normal, empty and error cases,
  zip-slip and size limits

## 4. Remaining Git plugins

- [x] 4.1 Implement `git-versioning`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 4.2 Implement `git-changelog`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 4.3 Implement `git-validation`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 4.4 Implement `git-hooks`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated

## 5. Utility and project plugins

- [x] 5.1 Implement `file-operations`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 5.2 Implement `archive-operations`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 5.3 Implement `json-operations`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 5.4 Implement `yaml-operations`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 5.5 Implement `process-execution`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 5.6 Implement `project-metadata`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 5.7 Implement `properties-extractor`; verify unit and TestKit tests cover its spec scenario, a second run reuses
  the configuration cache, and its README and catalog status are updated
- [x] 5.8 Implement `properties-validator`; verify unit and TestKit tests cover its spec scenario, a second run reuses
  the configuration cache, and its README and catalog status are updated
- [x] 5.9 Implement `environment-config`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 5.10 Implement `project-report`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated

## 6. Testing plugins

- [x] 6.1 Implement `test-conventions`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 6.2 Implement `integration-test`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 6.3 Implement `test-reporting`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 6.4 Implement `test-coverage`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 6.5 Implement `test-retry`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 6.6 Implement `test-fixtures`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated

## 7. Quality and documentation plugins

- [x] 7.1 Implement `code-quality`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 7.2 Implement `static-analysis`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 7.3 Implement `license-header`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 7.4 Implement `documentation-check`; verify unit and TestKit tests cover its spec scenario, a second run reuses
  the configuration cache, and its README and catalog status are updated
- [x] 7.5 Implement `readme-generator`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 7.6 Implement `api-documentation`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated

## 8. Dependency plugins

- [x] 8.1 Implement `dependency-policy`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 8.2 Implement `dependency-locking`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 8.3 Implement `dependency-report`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 8.4 Implement `dependency-updates`; verify tests cover its spec scenario, the task is declared cache-incompatible
  and absent from `check`, and its README documents the exception
- [x] 8.5 Implement `dependency-security`; verify tests cover its spec scenario, the task is declared cache-incompatible
  and absent from `check`, and its README documents the exception
- [x] 8.6 Implement `license-compliance`; verify tests cover its spec scenario, the task is declared cache-incompatible
  and absent from `check`, and its README documents the exception

## 9. Build plugins

- [x] 9.1 Implement `build-cache` as a settings plugin; verify unit and TestKit tests cover its spec scenario, a second
  run reuses the configuration cache, and its README and catalog status are updated
- [x] 9.2 Implement `build-performance`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 9.3 Implement `build-reproducibility`; verify unit and TestKit tests cover its spec scenario, a second run reuses
  the configuration cache, and its README and catalog status are updated
- [x] 9.4 Implement `build-compatibility`; verify unit and TestKit tests cover its spec scenario, a second run reuses
  the configuration cache, and its README and catalog status are updated

## 10. CI/CD plugins

- [x] 10.1 Implement `ci-detection`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 10.2 Implement `build-info`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 10.3 Implement `artifact-metadata`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 10.4 Implement `deployment-metadata`; verify unit and TestKit tests cover its spec scenario, a second run reuses
  the configuration cache, and its README and catalog status are updated
- [x] 10.5 Implement `release-automation`; verify unit and TestKit tests cover its spec scenario, a second run reuses
  the configuration cache, and its README and catalog status are updated

## 11. Security, publishing and container plugins

- [x] 11.1 Implement `sbom-generation`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 11.2 Implement `artifact-signing`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 11.3 Implement `build-provenance`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 11.4 Implement `maven-publishing`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 11.5 Implement `artifact-publishing`; verify unit and TestKit tests cover its spec scenario, a second run reuses
  the configuration cache, and its README and catalog status are updated
- [x] 11.6 Implement `secret-detection`; verify tests with a stub executable cover its spec scenario and literal
  arguments, and its README states which real tool runs were verified
- [x] 11.7 Implement `docker-conventions`; verify tests with a stub executable cover its spec scenario and literal
  arguments, and its README states which real tool runs were verified
- [x] 11.8 Implement `container-publishing` with Jib; verify tests cover its spec scenario, its tasks are declared
  cache-incompatible and absent from `build`, and its README documents the exception
- [x] 11.9 Implement `container-security`; verify tests with a stub executable cover its spec scenario and literal
  arguments, and its README states which real tool runs were verified
- [x] 11.10 Implement `helm-publishing`; verify tests with a stub executable cover its spec scenario and literal
  arguments, and its README states which real tool runs were verified

## 12. Composite conventions

- [x] 12.1 Implement `java-library`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 12.2 Implement `java-application`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated
- [x] 12.3 Implement `spring-boot-library`; verify unit and TestKit tests cover its spec scenario, a second run reuses
  the configuration cache, and its README and catalog status are updated
- [x] 12.4 Implement `spring-boot-application`; verify unit and TestKit tests cover its spec scenario, a second run
  reuses the configuration cache, and its README and catalog status are updated
- [x] 12.5 Implement `ci-cd-standard`; verify unit and TestKit tests cover its spec scenario, a second run reuses the
  configuration cache, and its README and catalog status are updated

## 13. Integration

- [x] 13.1 Turn the four `examples/` directories into runnable consumer builds; verify each builds against the toolkit
- [x] 13.2 Publish all modules to a temporary Maven repository and resolve one focused and one composite plugin by ID
  from a separate build; verify that build passes
- [x] 13.3 Run `./gradlew build` in a fresh clone twice; verify it passes, reuses the configuration cache, and
  `openspec validate --all --strict` passes

## 14. Publication conventions and upstream candidates

- [x] 14.1 Add POM details and the Javadoc JAR to `maven-publishing`; verify tests cover its spec scenarios and the
  plugins that build on it still pass
- [x] 14.2 Evaluate upstream candidates for `git-metadata`, `git-versioning`, `docker-conventions` and
  `helm-publishing`; verify the results are recorded in `design.md`
- [x] 14.3 Rebuild `helm-publishing` on the maintained Helm plugin; verify its tests pass, and that real Helm packages a
  chart with a dependency and pushes it to a local registry

## 15. Consolidate metadata plugins

- [x] 15.1 Merge the four metadata plugins into `build-metadata`; verify its tests cover every spec scenario of the
  originals, the full build passes with 54 plugins, and the CI example runs

## 16. Java version, data operations and release convention

- [x] 16.1 Set the Java version of all modules with `toolkitJavaVersion`; verify the full build passes with 21, and with
  25 when only that value changes
- [x] 16.2 Merge `json-operations` and `yaml-operations` into `data-operations`; verify its tests cover the spec
  scenarios of both
- [x] 16.3 Add `release-standard`; verify its tests cover its spec scenarios, including signatures of every published
  file
