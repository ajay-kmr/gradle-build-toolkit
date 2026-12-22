# Proposal

## Why

Plugins may be applied in any order, but eleven of them silently do nothing if the project never gets the Java plugin or
the
test tasks that they build on. A build then passes although, for example, no code was checked.

## What Changes

- These plugins warn when their project is configured without what they need: `code-quality`, `static-analysis`,
  `dependency-policy`, `test-coverage`, `test-conventions`, `integration-test`, `test-fixtures`, `test-retry`,
  `api-documentation`, `container-publishing` and `release-standard`.
- A new library, `plugin-support`, contains the code they share.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `implementation-standards`: a plugin without its prerequisite warns or fails.
- `shared-libraries`: a library for code of the plugins that needs the Gradle API.

## Impact

Builds that apply these plugins to projects without Java see new warnings. No build fails because of this change.
