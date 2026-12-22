# build-compatibility

Stops builds that run on an unsupported Gradle or Java version.

- **Plugin ID:** `dev.gradle.toolkit.build-compatibility` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** Gradle and Java version APIs
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.build-compatibility'
}

buildCompatibility {
    minimumGradle = '9.1'
    maximumJava = 25
}
```

## Configuration

In the `buildCompatibility` block:

| Property        | Type    | Default | Meaning                                                 |
|-----------------|---------|---------|---------------------------------------------------------|
| `minimumGradle` | String  | none    | Lowest supported Gradle version                         |
| `maximumGradle` | String  | none    | Highest supported Gradle version                        |
| `minimumJava`   | Integer | none    | Lowest supported major Java version for running Gradle  |
| `maximumJava`   | Integer | none    | Highest supported major Java version for running Gradle |

## Limits and prerequisites

- Limits are inclusive. The check runs at the end of configuration, so it fails every build that is not supported.
- The plugin itself needs the Java version of the toolkit, so a Gradle that runs on an older JDK fails to load it before
  this check can help.
- This concerns the Java that runs Gradle, not the toolchain that compiles the project.
