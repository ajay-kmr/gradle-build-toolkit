# Proposal

## Why

Task aliases belong to one project. In a build with many modules, every module has to repeat them.

## What Changes

- `toolkitSettings` gets `alias` and `aliases`, which define task aliases for all projects of the build.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `settings-plugin`: defines task aliases for the whole build.

## Impact

`settings` now depends on `task-aliases`. Builds that define no shared aliases do not change.
