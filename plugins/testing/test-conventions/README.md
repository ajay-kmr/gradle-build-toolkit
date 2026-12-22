# test-conventions

Runs Java tests on JUnit Platform in parallel with consistent logging.

- **Plugin ID:** `dev.gradle.toolkit.test-conventions` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle JVM test suites, JUnit Platform
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.test-conventions'
}

repositories {
    mavenCentral()
}
```

## Configuration

In the `testConventions` block. A Gradle property, in `gradle.properties` or with `-P`, changes a default without a
change to the build script. A value in the block wins over the Gradle property.

| Property           | Gradle property        | Type    | Default                | Meaning                                                    |
|--------------------|------------------------|---------|------------------------|------------------------------------------------------------|
| `junitVersion`     |                        | String  | `5.11.4`               | JUnit version for every test suite; see the limits         |
| `maxParallelForks` | `testMaxParallelForks` | Integer | half of the processors | Test processes that may run at once for each test task     |
| `junitParallel`    | `testJunitParallel`    | String  | `none`                 | What JUnit Jupiter runs at once on threads in each process |

```groovy
testConventions {
    maxParallelForks = 4
    junitParallel = 'classes'
}
```

## Parallel execution

- **Processes (`maxParallelForks`)**: Gradle spreads the test classes of a task over this many JVMs. It is on by
  default, because the processes share no memory. Set `1` to run the tests one after another. Gradle never starts more
  processes than `org.gradle.workers.max`.
- **Threads (`junitParallel`)**: `classes` runs test classes at once and keeps the methods of a class on one thread;
  `all` runs classes and methods at once; `none` sets nothing, so a `junit-platform.properties` file of the project
  decides. It is off by default, because the tests must be thread-safe. Other values fail the build.
- To change one task only, set it after the plugins: `tasks.named('integrationTest') { maxParallelForks = 1 }`.

## Limits and prerequisites

- It takes effect when a Java plugin is applied. Without one, the build shows a warning. It adds JUnit Jupiter and the
  platform launcher to every test suite, so a repository that has them is needed.
- A platform (BOM) that manages a newer JUnit version wins over `junitVersion`; an older one does not. To let the
  platform decide in both cases, set an empty version: `testConventions { junitVersion = '' }`. JUnit is then added
  without a version, and the build fails if no platform sets one. The Spring Boot conventions do this.
- Parallel processes apply to every `Test` task, also `integrationTest`. Tests that share a fixed port, a file or a
  database can fail when they run at once: give each process its own resource, for example with the system property
  `org.gradle.test.worker`, or set `maxParallelForks` to `1`.
- Each process has its own heap, so the memory for tests is the heap size times `maxParallelForks`.
