# api-documentation

Configures Javadoc and packages it.

- **Plugin ID:** `dev.gradle.toolkit.api-documentation` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle Javadoc
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java-library'
    id 'dev.gradle.toolkit.api-documentation'
}

apiDocumentation {
    links = ['https://docs.oracle.com/en/java/javase/21/docs/api/']
}
```

## Configuration

In the `apiDocumentation` block:

| Property        | Type           | Default                | Meaning                                                            |
|-----------------|----------------|------------------------|--------------------------------------------------------------------|
| `title`         | String         | `<name> <version> API` | Title of the documentation                                         |
| `links`         | List of String | empty                  | Base URLs of Javadoc to link to                                    |
| `failOnWarning` | Boolean        | `false`                | Whether Javadoc warnings, such as missing comments, fail the build |

## Tasks

| Task         | What it does                    |
|--------------|---------------------------------|
| `javadoc`    | Generates the documentation     |
| `javadocJar` | Packages it; part of `assemble` |

## Limits and prerequisites

- It takes effect when a Java plugin is applied. Without one, the build shows a warning. Kotlin documentation is not
  covered.
- `links` needs network access to the linked sites when Javadoc runs.
