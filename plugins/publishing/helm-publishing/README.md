# helm-publishing

Lints, packages and pushes a Helm chart.

- **Plugin ID:** `dev.gradle.toolkit.helm-publishing` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** `io.github.build-extensions-oss.helm` 3.3.1
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.helm-publishing'
}

helmPublishing {
    registry = 'oci://registry.example.com/charts'
    allowPush = providers.environmentVariable('CI').present
}
```

## Configuration

In the `helmPublishing` block:

| Property         | Type      | Default           | Meaning                                                   |
|------------------|-----------|-------------------|-----------------------------------------------------------|
| `executable`     | String    | `helm`            | Name or path of the executable                            |
| `chartDirectory` | Directory | `src/main/helm`   | Chart directory                                           |
| `chartVersion`   | String    | from `Chart.yaml` | Chart version                                             |
| `appVersion`     | String    | from `Chart.yaml` | Application version                                       |
| `registry`       | String    | required to push  | OCI registry, such as `oci://registry.example.com/charts` |
| `allowPush`      | Boolean   | `false`           | Whether charts may be pushed                              |
| `timeoutSeconds` | Long      | `300`             | How long each Helm command may take                       |

## Tasks

| Task          | What it does                                                                           |
|---------------|----------------------------------------------------------------------------------------|
| `helmLint`    | Checks the chart                                                                       |
| `helmPackage` | Bundles the chart's dependencies, then checks and packages it into `build/helm/charts` |
| `helmPush`    | Packages the chart and pushes it                                                       |

## Limits and prerequisites

- Helm 3.8 or later must be installed. Verified with Helm 4.3.3.
- Nothing runs Helm as part of `build` or `check`.
- The chart's name and version come from `Chart.yaml`, not from the Gradle project. Set `chartVersion = project.version`
  to keep them in step.
- It wraps the upstream plugin, so value files, filtering, further charts and everything else it offers are available in
  its `helm` block, which takes precedence. `helmPush` covers the main chart only.
- Upstream can publish to ChartMuseum, Artifactory, Nexus, Harbor and GitLab, but not to OCI registries. `helmPush` uses
  Helm itself for that.
- Log in before pushing with `helm registry login`. The plugin handles no credentials.
