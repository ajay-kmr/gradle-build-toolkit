# Proposal

## Why

Organizations want all projects to use the dependency versions of one BOM. Gradle only recommends those versions: a
project that asks for a higher one gets it without a message.

## What Changes

- `dependency-policy` gets `bom`, `bomExceptions` and `failOnUnmanaged`. It adds the BOM to every source set and checks
  that it is followed.
- `settings` gets `bom`, which applies this to every Java project of a build.
- Add the example `company-bom` and `docs/bom.md`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `dependency-plugins`: BOM enforcement.
- `settings-plugin`: one BOM per build.

## Impact

Nothing changes without `bom`. The `settings` plugin now depends on `dependency-policy`.
