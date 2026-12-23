# Proposal

## Why

`gradle-workspace` builds and tests the repositories one after another, although many do not need each other.

## What Changes

- `build`, `test`, `check` and `clean` run repositories at the same time if none needs the other.
- What a repository needs is read from its Gradle files and the order of `repositories.conf`.
- New setting `WORKSPACE_JOBS`: how many at once. `1` is the former behaviour.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `gradle-workspace`: repositories run in dependency order instead of the listed order.

## Impact

Output appears when a repository ends, not as it comes. After a failure the repositories that already run are finished
first. Tests of different repositories can run at the same time, so they must not share a fixed port or file.
