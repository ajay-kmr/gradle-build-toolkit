# Gradle wrapper

The wrapper distribution is pinned in `wrapper/gradle-wrapper.properties`. To update it:

```bash
./gradlew wrapper --gradle-version <version>
```

Library and plugin versions are in `libs.versions.toml`. The Java version is `toolkitJavaVersion` in
`gradle.properties`; see
[compatibility](../docs/java-and-gradle-compatibility.md).
