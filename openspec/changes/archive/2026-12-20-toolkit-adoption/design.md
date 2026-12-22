# Design

## Context

Gradle must find a settings plugin before running it, so consumers keep a `pluginManagement` block with the
repository URL. Everything else can move into the plugin.

## Goals / Non-Goals

**Goals:** one version per build; no new dependencies on the settings classpath; works in multi-module builds.

**Non-Goals:** managing upstream plugin versions; a BOM for the shared libraries; Jenkins server configuration.

## Decisions

- **Versions through `resolutionStrategy.eachPlugin`.** It covers every plugin with the toolkit's ID prefix, so new
  plugins need no list. Alternative: depend on all plugins, which would load Spring Boot, Jib and others into every
  consumer build.
- **The version comes from a resource written at build time**, so it always equals the version of the plugin itself.
- **An explicit version wins**, which leaves a way to hold one plugin back.
- **`settings` does not apply `build-cache`.** That would put more toolkit classes on the settings classpath. The two
  can be applied together.
- **JGit stays on 7.x.** 8.0.0 is a new major release from December 2026. Moving to it is a separate decision.
- **YAML 1.2 values.** Jackson 3 reads `yes`, `no`, `on` and `off` as text under every schema it offers. The core schema
  keeps `True`, `~` and `0x1F` as they were; a small schema on top keeps `08` as text, which Jackson would reject.
  Alternatives: keep YAML on Jackson 2, which preserves these booleans but adds a second Jackson; override Jackson's
  parser, which ties the toolkit to its internals.
- **Jenkins runs `clean build`.** The JUnit step rejects old reports, which an up-to-date test task would leave behind.

## Risks / Trade-offs

- A Helm values file with `enabled: no` is written as `enabled: "no"` after a merge, which Helm takes for true →
  documented in the READMEs and the changelog; write `false` instead.
- Gradle may reject a version for a plugin that a parent project already loaded → a test covers it with a plugin that
  brings another one along.
- `main` publishes whatever `toolkitVersion` says → documented in `docs/jenkins.md`.
