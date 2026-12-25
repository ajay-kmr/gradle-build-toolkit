# Proposal: Fix Multi-Repo Review Findings

## Why
A review found cases where the plugin runs the wrong work without an error, fails without need, or logs secrets.

## What Changes
- Plans run repositories in the order they list; operations configured without a block run; the last `tasks` assignment in a block wins.
- Missing tasks of included builds and commits with nothing to commit are skipped instead of failing.
- Exclusions and options of missing tasks are left out with a warning.
- Operations in the wrong block are rejected; text settings accept providers.
- Git never uses a surrounding repository, also if the path contains a colon.
- A console option in `gradle.arguments` no longer breaks the run.
- Unset providers in the environment or in Git options fail only multi-repo tasks; `verbose = 'false'` is false.
- Processes can clean up before they are killed, so that Git does not leave lock files.
- Logged command lines hide `-P`/`-D` values and URL credentials.
- Windows shell commands keep their own quotes.

## Impact
- Affected specs: multi-repository-execution
- Builds that relied on several `tasks` assignments in one block adding up need separate blocks.
