# build-reproducibility

Makes archives independent of file order, times and the machine's default permissions.

- **Plugin ID:** `dev.gradle.toolkit.build-reproducibility` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** Gradle archive tasks
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java'
    id 'dev.gradle.toolkit.build-reproducibility'
}
```

## Limits and prerequisites

- It covers every archive task: JAR, WAR, ZIP and TAR. There is nothing to configure.
- Files are stored with permissions 0755 if their owner can execute them and 0644 otherwise, replacing any permissions
  set elsewhere.
- File contents must be reproducible too. Compile with a toolchain, and avoid writing the build time into files.
