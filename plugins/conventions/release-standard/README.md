# release-standard

The standard setup for releasing a Java project: publishing, signing, SBOM and provenance.

- **Plugin ID:** `dev.gradle.toolkit.release-standard` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Composite convention plugin
- **Builds on:** maven-publishing, artifact-signing, sbom-generation, build-provenance
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.java-library'
    id 'dev.gradle.toolkit.release-standard'
}

mavenPublishing {
    repositoryUrl = 'https://repo.example.com/releases'
}

artifactSigning {
    enabled = providers.environmentVariable('CI').present
}
```

## Tasks

| Task             | What it does                                                              |
|------------------|---------------------------------------------------------------------------|
| `prepareRelease` | Builds and checks everything a release consists of, without publishing it |
| `publish`        | Publishes the release to the configured repository                        |

## Limits and prerequisites

- It applies the toolkit plugins listed above. Configure each with its own extension, described in its README.
- The SBOM and provenance are published next to the JAR, with the classifiers `cyclonedx` and `provenance`.
- Signing stays off until `artifactSigning.enabled` is set. Then every published file is signed, including the SBOM and
  provenance.
- The provenance statement itself says that it is unsigned. A signature file next to it shows who published it, not that
  the build was isolated.
- It takes effect when a Java plugin is applied. Without one, the build shows a warning. `publish` does not run the
  tests; run `prepareRelease` with it.
- Checking the version and creating a Git tag are separate. Use `release-automation` for that.
