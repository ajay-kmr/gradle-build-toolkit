# Proposal

## Why

Three checks can pass without checking anything, so a consumer believes in protection that is not there. YAML values
such as `no` also change their meaning silently when files are merged.

## What Changes

- **BREAKING** `test-coverage`: with a minimum, code without any tests counts as uncovered instead of being skipped.
- **BREAKING** `dependency-policy`: a banned module that is not `group:name` or `group:name:version` is an error.
- **BREAKING** `dependency-locking`: an unknown configuration name is an error. A missing lock file causes a warning.
- **BREAKING** `data-operations` and `environment-config`: an unquoted `yes`, `no`, `on` or `off` as a YAML value is an
  error unless `allowBooleanWords` is set.
- Every check plugin needs a test for having nothing to check or being misconfigured.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-plugins`: coverage of code without tests.
- `dependency-plugins`: invalid policy patterns, unknown configurations and missing lock files.
- `utility-plugins`, `project-plugins`: ambiguous YAML values.
- `shared-libraries`: finding ambiguous YAML values.
- `implementation-standards`: checks do not pass silently.

## Impact

Builds that passed without being checked can now fail. Nothing is released yet, so no published behavior changes.
