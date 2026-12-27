# Architecture

## Layers

1. **Consuming builds** apply published toolkit plugins.
2. **Toolkit plugins** provide conventions, wrappers, custom tasks, or composite conventions.
3. **Shared libraries** expose stable APIs and isolate third-party implementations.
4. **Gradle and upstream ecosystem** provide core capabilities and mature integrations.

## Tools

`tools/` has scripts that work on builds from outside, such as the deprecated `gradle-workspace`. They are not Gradle modules and are
not published. A capability belongs there only if it has to run before the toolkit's plugins are available.

## Implementation strategies

- `EXISTING_PLUGIN_WRAPPER`: configure an established Gradle plugin.
- `EXISTING_TOOL_WRAPPER`: invoke or integrate an established CLI tool.
- `JAVA_LIBRARY_ADAPTER`: expose a stable toolkit API over a Java library.
- `CUSTOM_ADAPTER`: combine custom orchestration with shared adapters.
- `GRADLE_CORE_EXTENSION`: configure Gradle's built-in capabilities.
- `CUSTOM_IMPLEMENTATION`: implement a capability not adequately covered upstream.
- `COMPOSITE_PLUGIN`: compose toolkit plugins without duplicating their logic.

## Design rules

- Prefer mature upstream implementations over reimplementing complex functionality.
- Keep third-party types out of public toolkit APIs.
- Do not perform filesystem or process I/O during plugin application/configuration.
- Use typed tasks, declared inputs/outputs, lazy properties and injected Gradle services.
- Design custom tasks for configuration-cache compatibility.
- Keep plugin IDs stable and document compatibility.
- Avoid plugin-to-plugin implementation coupling; share through libraries or plugin composition.
- Settings-scoped capabilities must be implemented as settings plugins where required.

## Status

Every plugin is implemented and has functional tests. None is released or validated beyond the versions in
[compatibility](java-and-gradle-compatibility.md). Each
plugin's README says what was not verified, such as runs with the real Gitleaks or Trivy.

## Configuration cache exceptions

These tasks wrap upstream plugins that cannot support the configuration cache. They run only on request and are never
part of `check` or `build`: `dependencyUpdates`, `scanDependencies`, `checkLicenses` and `publishContainer`.
