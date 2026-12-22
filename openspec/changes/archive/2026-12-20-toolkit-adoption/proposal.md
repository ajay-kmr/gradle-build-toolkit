# Proposal

## Why

The toolkit is implemented but awkward to adopt: consumers repeat a version for every plugin, nothing builds or
publishes it automatically, and it passes outdated libraries on to consumers.

## What Changes

- Add a settings plugin `settings` that gives all toolkit plugins one version and sets the dependency repositories.
- Add a `Jenkinsfile` that validates and builds every branch and publishes from `main`.
- Update JGit to 7.8.1, Jackson to 3.3.1 and Commons Compress to 1.28.0.
- Remove the `config/` directory, which held only placeholders, and rename `openspec/README (2).md`.

## Capabilities

### New Capabilities

- `settings-plugin`: one toolkit version and the dependency repositories for a whole build.

### Modified Capabilities

- `plugin-catalog`: the catalog grows to 55 plugins.
- `shared-libraries`: how YAML values are read and written.
- `testing-and-publishing`: a pipeline runs the quality gates and publishes.

## Impact

Consumers can drop versions from build scripts. In YAML, unquoted `yes`, `no`, `on` and `off` become text. Jenkins needs
the setup in
`docs/jenkins.md`.
