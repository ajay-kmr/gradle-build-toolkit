# Design

## Context

Gradle skips JaCoCo's verification without coverage data, ignores missing lock state by default, and the policy compared
patterns that could never match. Jackson 3 reads `yes`, `no`, `on` and `off` as text, while Helm reads booleans.

## Goals / Non-Goals

**Goals:** fail, or at least warn, whenever a configured check has no effect.

**Non-Goals:** counting integration tests in coverage; changing the default lock mode.

## Decisions

- **Let JaCoCo run without data** instead of adding a check of our own. It then reports 0%, and code without executable
  lines, such as interfaces, still passes.
- **Warn about a missing lock file, do not fail.** Otherwise, applying the plugin would break a project before its first
  lock file exists. `strict` mode fails already.
- **Find ambiguous words in the event stream.** Parsed values no longer tell whether a word was quoted or tagged. Keys
  are
  exempt, because `on` is a common key, for example in GitHub workflows.
- **An error with an opt-out, not a warning.** The wrong value would otherwise reach a deployment.

## Risks / Trade-offs

- The lock file warning is not repeated when the configuration cache is reused → documented; `strict` always fails.
- Files for tools that expect `yes` need `allowBooleanWords` → the message says so.
