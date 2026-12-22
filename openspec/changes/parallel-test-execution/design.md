# Design

## Context

Gradle offers parallel test processes (`maxParallelForks`). JUnit Jupiter offers parallel threads inside a process.

## Goals / Non-Goals

**Goals:** parallel tests without configuration; every setting can be changed without a change to the plugin.

**Non-Goals:** parallel execution of Gradle tasks or projects (`org.gradle.parallel`); splitting tests over CI agents.

## Decisions

- **Processes on by default, threads off.** Processes share no memory, so most test suites run unchanged. Threads need
  thread-safe tests, which the plugin cannot know.
- **Half of the processors**, as Gradle recommends, to leave room for other tasks of a parallel build.
- **Gradle properties as defaults of the extension**, as in `spring-boot-service-library`, so that CI or a developer
  can change the value with `-P` or `gradle.properties`. The build script wins.
- **`none` sets no JUnit setting**, so that a `junit-platform.properties` file of the project still decides. System
  properties would override that file.
- **One `junitParallel` value instead of JUnit's three settings.** `classes` and `all` cover the usual cases; other
  settings go into `junit-platform.properties`.

## Risks / Trade-offs

- Tests with shared fixed resources fail in parallel → documented, with the property that turns it off.
- Memory for tests is the heap size times the number of processes → documented.
