# Design

## Context

Gradle's `platform` lets higher versions win. `enforcedPlatform` overrides them silently, and Gradle refuses to publish
a
library that uses it.

## Goals / Non-Goals

**Goals:** one setting per build; errors that name the cause; reviewable exceptions; publishable libraries.

**Non-Goals:** stopping a project from removing the setting; checking test dependencies or Gradle plugins.

## Decisions

- **`platform` plus a check**, for the reasons above.
- **Read the managed versions from the resolved graph.** It contains the constraints of the BOM and of those it imports,
  so
  nothing is downloaded or parsed again.
- **Libraries get the BOM in `api` too.** Otherwise, their published API would have dependencies without a version.
- **`settings` applies `dependency-policy`.** A BOM without its check would not be enforced, and nobody would notice.
  This
  also brings the other rules of that plugin. It adds only toolkit classes to the settings classpath.
- **A version equal to that of the BOM is an error too**, because it would stop following the BOM with its next release.
- **Unlisted dependencies cause a warning by default**, since a new BOM is rarely complete.

## Risks / Trade-offs

- If a BOM and one it imports set different versions, either is accepted → documented.
- Enforcement ends where a project does not use the toolkit → documented; require the build before merging.
