# ci-detection

Detects the CI system that runs the build.

- **Plugin ID:** `dev.gradle.toolkit.ci-detection` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** environment-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.ci-detection'
}

def inCi = ciEnvironment.ci
tasks.register('greet') {
    doLast { println inCi.get() ? 'Hello CI' : 'Hello developer' }
}
```

## Tasks

| Task     | What it does                                        |
|----------|-----------------------------------------------------|
| `ciInfo` | Prints the detected system, build number and branch |

## Limits and prerequisites

- The `ciEnvironment` extension has read-only providers: `ci`, `provider`, `buildNumber` and `branch`. The last two are
  absent if unknown.
- For a pull request, `branch` is the source branch. For a tag build it is absent.
- Other systems are recognized only by `CI=true`, as `GENERIC`, without build number or branch.
