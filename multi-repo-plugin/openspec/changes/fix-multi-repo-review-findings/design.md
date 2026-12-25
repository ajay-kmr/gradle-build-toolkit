# Design: Fix Multi-Repo Review Findings

## Decisions
- All operation groups of an extension or plan write to one shared list, so declaration order holds with and without blocks.
- The task probe looks into included builds through Gradle's internal build state, because no public API exists. If that fails, the task counts as present and Gradle itself reports a problem.
- Exclusions may be abbreviated, so the probe uses Gradle's internal name matcher for them. If it is missing, exclusions are kept.
- Long options that are not in a fixed list of Gradle's own options count as task options, but only when the last task is missing.
- After a commit exits with 1, `git commit --dry-run` tells an empty commit from one that a hook rejected.
- A stopped process gets SIGTERM before its descendants do, so that a shell does not start its next command. What is left after 5 seconds is killed.
- All `-P` and `-D` values are hidden, because names do not reliably show which ones are secret.

## Risks
- The output of commands is not masked.
- The Windows command line is covered only by a unit test of the arguments, not by a run on Windows.
