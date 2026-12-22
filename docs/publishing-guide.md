# Publishing guide

`./gradlew publish` publishes all plugins, their marker artifacts and the shared libraries:

```bash
./gradlew publish -PtoolkitPublishUrl=https://repo.example.com/releases -PtoolkitVersion=1.0.0
```

- Provide credentials as `ORG_GRADLE_PROJECT_toolkitRepositoryUsername` and
  `ORG_GRADLE_PROJECT_toolkitRepositoryPassword`. Never commit them.
- A `file:` URL needs no credentials. Use one to try a release out.
- Without `toolkitPublishUrl`, no repository is configured and nothing is published.

Artifacts and plugin IDs use the group `dev.gradle.toolkit`, set as `toolkitGroup` in `gradle.properties`.

Consumers should apply the [`settings`](../plugins/conventions/settings/README.md) plugin, which gives all toolkit
plugins one version. Jenkins publishes from `main`; see [Jenkins](jenkins.md).

Consumers also need Maven Central and the Gradle Plugin Portal in `pluginManagement`, because some plugins depend on
upstream plugins.
