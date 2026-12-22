# Proposal

## Why

Building the toolkit with its own plugins showed that `maven-publishing` uploads every project with a Gradle plugin
twice, since Gradle adds a publication of its own. With signing, publishing such a project fails.

## What Changes

- `maven-publishing` uploads and signs a project with `java-gradle-plugin` once, whatever the order of the plugins.
- The toolkit's own code follows its `code-quality` rules. An `.editorconfig` keeps IntelliJ IDEA from adding wildcard
  imports.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `publishing-plugins`: projects with a Gradle plugin are published once.

## Impact

The publication `pluginMaven` is skipped if it has the same coordinates as `maven`. Plugin markers do not change.
