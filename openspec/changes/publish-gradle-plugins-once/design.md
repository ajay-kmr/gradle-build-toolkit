# Design

## Context

`java-gradle-plugin` creates the publication `pluginMaven` at the end of the configuration. Ours, `maven`, exists from
the start, so that build scripts, `artifact-publishing` and `release-standard` can add to it.

## Goals / Non-Goals

**Goals:** one upload for each version; signing works.

**Non-Goals:** building the toolkit with its own plugins, which needs a released version first.

## Decisions

- **Keep `maven` and skip `pluginMaven`**, because only `maven` has the files that other plugins added.
- **Skip only with equal coordinates.** If a project gives them different ones, it wants both.
- **Keep the parse errors and the malformed-URL error without a cause**, as documented in the code. The URL can contain
  a token, and the other messages already have all details.

## Risks / Trade-offs

- Changes that a build script makes to `pluginMaven` only are not published → documented.
