# artifact-publishing

Adds extra files to the project's Maven publication.

- **Plugin ID:** `dev.gradle.toolkit.artifact-publishing` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** maven-publishing
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java-library'
    id 'dev.gradle.toolkit.artifact-publishing'
}

artifactPublishing {
    files {
        config { file = project.file('config/defaults.yaml') }
    }
}
```

## Configuration

In the `artifactPublishing` block:

| Property                        | Type   | Default          | Meaning                                              |
|---------------------------------|--------|------------------|------------------------------------------------------|
| `files.&lt;name&gt;.file`       | File   | required         | The file; if a task creates it, that task runs first |
| `files.&lt;name&gt;.classifier` | String | the entry's name | Maven classifier                                     |
| `files.&lt;name&gt;.extension`  | String | that of the file | Maven extension                                      |

## Limits and prerequisites

- It applies `maven-publishing`, which holds the repository settings and publishing tasks.
- In a Java project, the files join the same publication as the JAR. They are listed in neither POM nor Gradle metadata,
  so consumers request them by classifier.
- Inside `files { name { ... } }`, use `project.file('...')`, because `file` is the property.
