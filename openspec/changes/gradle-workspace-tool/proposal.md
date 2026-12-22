# Proposal

## Why

A project split into many Gradle repositories needs one command that publishes the toolkit and then builds, tests and
runs the repositories in dependency order. One project has such a script, with its own names in the code. It depends on
the toolkit's build, and any other project could use it.

## What Changes

- New tool `tools/gradle-workspace`: a shell script, taken from that project and made independent of it.
- What belongs to a project is in its own files: `workspace.conf` and `repositories.conf`.

## Capabilities

### New Capabilities

- `gradle-workspace`: build, test, run and manage many Gradle repositories as one workspace.

### Modified Capabilities

None.

## Impact

The toolkit now has a tool that is neither a plugin nor a library. It is not a Gradle module and is not published.
