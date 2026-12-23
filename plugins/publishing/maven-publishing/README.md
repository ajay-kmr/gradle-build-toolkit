# maven-publishing

Publishes a Java project to a Maven repository.

- **Plugin ID:** `dev.gradle.toolkit.maven-publishing` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle Maven Publish
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'java-library'
    id 'dev.gradle.toolkit.maven-publishing'
}

mavenPublishing {
    repositoryUrl = 'https://repo.example.com/releases'
    snapshotRepositoryUrl = 'https://repo.example.com/snapshots'
    licenseName = 'Apache-2.0'
    licenseUrl = 'https://www.apache.org/licenses/LICENSE-2.0'
    scmUrl = 'https://git.example.com/team/library'
    developers {
        ada { fullName = 'Ada Lovelace'; email = 'ada@example.com' }
    }
}
```

## Configuration

In the `mavenPublishing` block:

| Property                | Type      | Default                                 | Meaning                                                             |
|-------------------------|-----------|-----------------------------------------|---------------------------------------------------------------------|
| `repositoryUrl`         | String    | `mavenRepositoryUrl` property           | URL of the repository; without it only local publishing is possible |
| `snapshotRepositoryUrl` | String    | `mavenSnapshotRepositoryUrl` property   | URL for versions ending in `-SNAPSHOT`, if different                |
| `includeJavadoc`        | Boolean   | `true`                                  | Whether to publish a Javadoc JAR                                    |
| `projectUrl`            | String    | `pomProjectUrl` property, else `scmUrl` | Home page of the project                                            |
| `licenseName`           | String    | `pomLicenseName` property               | Name of the license                                                 |
| `licenseUrl`            | String    | `pomLicenseUrl` property                | Address of the license text                                         |
| `scmUrl`                | String    | `pomScmUrl` property                    | Address of the Git repository, as used in a browser                 |
| `developers`            | Container | empty                                   | Developers by ID, each with `fullName` and `email`                  |

## Tasks

| Task                  | What it does                            |
|-----------------------|-----------------------------------------|
| `publishToMavenLocal` | Publishes to the local Maven repository |
| `publish`             | Publishes to the configured repository  |

## Limits and prerequisites

- With a Java plugin, it publishes the JAR, sources, Javadoc, POM and Gradle metadata as the publication `maven`.
- With `java-gradle-plugin`, Gradle adds the same content again as `pluginMaven`. It is skipped, so that each version is
  uploaded once. The plugin markers are published as usual. To change what is published, configure `maven`.
- The POM also gets the project's name and description. Details without a value are left out.
- Set values that all projects share, such as `pomLicenseName`, once in `gradle.properties`.
- It wraps Gradle's `maven-publish`. Anything else can be set in the usual `publishing` block, which takes precedence
  for single values such as the POM name.
- Building the Javadoc JAR is part of `assemble`, so malformed Javadoc fails the build. Set `includeJavadoc = false` to
  avoid that.
- Credentials are the Gradle properties `internalUsername` and `internalPassword`, for example set as
  `ORG_GRADLE_PROJECT_internalUsername`. Never commit them.
- Plain `http://` repositories are rejected by Gradle.
- `application-local.yml`, `application-local.yaml` and `application-local.properties` are left out of
  every archive of the project, since they often hold passwords. Never publish with `-PincludeLocalConfiguration=true`.
