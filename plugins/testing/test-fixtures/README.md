# test-fixtures

Enables Java test fixtures and keeps them out of publications.

- **Plugin ID:** `dev.gradle.toolkit.test-fixtures` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle Java Test Fixtures
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java-library'
    id 'dev.gradle.toolkit.test-fixtures'
}
```

## Configuration

In the `testFixtures` block:

| Property  | Type    | Default | Meaning                                          |
|-----------|---------|---------|--------------------------------------------------|
| `publish` | Boolean | `false` | Whether to publish the fixtures with the project |

## Limits and prerequisites

- It takes effect when a Java plugin is applied. Without one, the build shows a warning. Put shared test code in
  `src/testFixtures/java`.
- Other modules use the fixtures with `testImplementation testFixtures(project(':lib'))`.
