# Changelog

## 0.1.0-SNAPSHOT

- Initial architecture and module scaffold.
- Implemented the 11 shared libraries and all plugins.
- `build-cache` is a settings plugin: apply it in `settings.gradle`.
- `maven-publishing` fills in POM licence, developer and source-control details and publishes a Javadoc JAR by default.
- `helm-publishing` wraps a maintained Helm plugin: it bundles chart dependencies and writes packages to
  `build/helm/charts`.
- `build-metadata` replaces `project-metadata`, `build-info`, `artifact-metadata` and `deployment-metadata`. It writes
  JSON files to `build/metadata`.
- The toolkit is built for Java 21 instead of 25. `toolkitJavaVersion` in `gradle.properties` sets the version for all
  modules.
- `data-operations` replaces `json-operations` and `yaml-operations`. Its task types are `ValidateData`, `MergeData` and
  `ConvertData`.
- New convention `release-standard`: publishing, signing, SBOM and provenance in one plugin.
- `docker-conventions` and `container-publishing` choose a base image with the project's own Java version by default.
- New settings plugin `settings`: one toolkit version and the dependency repositories for a whole build.
- `Jenkinsfile` builds and tests every branch and publishes from `main`; see `docs/jenkins.md`.
- Updated JGit to 7.8.1, Jackson to 3.3.1 and Commons Compress to 1.28.0.
- YAML follows version 1.2: unquoted `yes`, `no`, `on` and `off` are text instead of booleans, and numbers may not
  contain `_`. JSON and YAML may be nested at most 500 levels deep.
- YAML tasks of `data-operations` and `environment-config` fail on an unquoted `yes`, `no`, `on` or `off`, unless
  `allowBooleanWords` is set.
- `test-coverage`: with a minimum, a module that has code but no tests now fails instead of being skipped.
- `dependency-locking` warns when the lock file is missing, and fails for unknown configuration names.
- `dependency-policy` fails for banned modules that are not `group:name` or `group:name:version`.
- `artifact-signing` fails if it is enabled in a project without a publishing plugin.
- `properties-validator` fails if it has rules but no files, and `validateGit` fails without any rule.
- `license-header` fails in a project without a Java plugin.
- `settings` and `dependency-policy` have a `bom` option: it adds a BOM to every Java project and fails `check` if it is
  not followed. See `docs/bom.md`.
- New plugin `task-aliases`: run tasks under names that the project defines, such as `install` for `build`. The Java and
  Spring Boot conventions include it, without any aliases.
- `settings` can define task aliases for all projects of a build.
- Eleven plugins that need a Java plugin or test tasks, such as `code-quality`, now warn if the project has none. They
  share the new library `plugin-support`.
- `docker-conventions` and `container-publishing` skip Spring Boot projects whose `bootJar` is disabled, and libraries
  with `spring-boot-library`.
- The Spring Boot conventions no longer ask for the JUnit version of `test-conventions`: the version that Spring Boot
  manages applies. `testConventions.junitVersion` may be empty, to leave the version to a platform.
- `maven-publishing` publishes projects with a Gradle plugin once instead of twice, and can sign them.
- Fixed YAML files with a list at the top level: each item was read as a separate document.
- Removed the empty `config/` directory.
- New conventions `spring-boot-service-library` and `spring-boot-service-application`: `spring-boot-library` or
  `spring-boot-application`, and `static-analysis`, with the settings of a service. Values come from the repository's
  `gradle.properties` and `config/quality`, and from the plugin if the repository has none.
- `test-conventions` runs test classes in parallel processes by default: `maxParallelForks` is half of the processors
  instead of `1`. The Gradle properties `testMaxParallelForks` and `testJunitParallel` set the defaults; `junitParallel`
  turns on JUnit Jupiter's threads.
- The Spring Boot conventions use Spring Boot 4.2.1.
- New tool `tools/gradle-workspace`: builds, tests and runs many Gradle repositories in dependency order, and runs a Git
  command in all of them. It comes from `medharyx-developer-toolkit` (then `medharyx-build-scripts`), commit `172969a`.
- `application-local.yml`, `application-local.yaml` and `application-local.properties` no longer get into JARs, WARs,
  other
  archives or container images. The Java and Spring Boot conventions, `maven-publishing`, `docker-conventions` and
  `container-publishing` leave them out. An executable JAR started with the profile `local` needs the file from outside,
  or a build
  with `-PincludeLocalConfiguration=true`.
- `spring-boot-service-library` and `spring-boot-service-application` have the tasks `fastTest`, `mediumTest`,
  `slowTest`
  and `verySlowTest`. They run the test classes by the JUnit tags `medium`, `slow` and `very-slow`. `test` still runs
  all tests.
- `tools/gradle-workspace` runs repositories that do not need each other at the same time. `WORKSPACE_JOBS` sets how
  many;
  `1` runs them one after another, as before.
- New plugin `openapi-generation`: generates Spring Boot server interfaces and HTTP clients from OpenAPI documents. The
  quality and coverage plugins leave the generated code out.
- `license-header` leaves out sources in `build/generated`.
- `multi-repo-plugin` has workspace tasks: `buildAll`, `installAll`, `testAll`, `checkAll`, `cleanAll`, `runApp`,
  `statusAll`, `showConfig`, `cloneAll`, `gitAll` and `execAll`. They build repositories in dependency order, several at
  the same time, and need no Bash.
- `tools/gradle-workspace` is deprecated: use these tasks. Unlike the script, they fail for an unknown name in
  `WORKSPACE_ONLY`.
- `process-utils` has `ServiceRunner`: starts long-running programs together, restarts them and stops them, all or by
  name.
- `multi-repo-plugin` has a task for each common Git command: `pullAll`, `pushAll`, `switchAll`, `checkoutAll`,
  `branchAll`, `addAll` and `commitAll`. `gitAll` still runs any other.
- `multi-repo-plugin`: `./gradlew <task> --help` shows the options of a task, and examples for the workspace tasks. Run
  `./gradlew wrapper` once to get it.
- New plugin `local-services`: starts, stops and shows the services of a project on this machine, with the tasks
  `startLocal`, `stopLocal`, `statusLocal` and a start and a stop task for each service. The catalog has 60 plugin
  modules.
- `ForegroundJavaTask` is in `local-services`, not in `multi-repo-plugin`.
- `process-utils` has `LocalServices`, for projects whose services need more than fixed values.
