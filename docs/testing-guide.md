# Testing guide

- **Unit tests** (JUnit 5) cover logic that needs no Gradle, mainly in `libraries/`.
- **Functional tests** run a real consumer build with `TestBuild` from `test-support`, which wraps Gradle TestKit.

## Functional tests

```java
TestBuild build = TestBuild.in(dir).apply("git-metadata,core:java", "version = '1'").gitRepository("first");
build.

runReusingCache("gitMetadata");
```

- `apply` takes toolkit module names, or Gradle plugins prefixed with `core:`, and the rest of the build script.
- Configuration cache is always on. `runReusingCache` fails unless a later run reuses it.
- `stubExecutable` creates a stand-in for a tool such as Helm and records the arguments it receives.
- `mavenModule` creates modules in a local repository, so dependency tests need no network.
- CI variables of the machine do not reach the test build. Set the ones you need with `env`.

Cover the plugin's scenario from its OpenSpec specification, a failure with its message, and cache reuse.

The plugins that wrap upstream tools download them from Maven Central the first time. Downloads are kept in
`.gradle/testkit`.
