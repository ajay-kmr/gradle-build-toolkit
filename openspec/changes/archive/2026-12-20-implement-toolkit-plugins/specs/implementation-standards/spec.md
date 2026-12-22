# Spec Delta

## ADDED Requirements

### Requirement: Declared configuration-cache exceptions

A task wrapping an upstream tool that cannot support configuration cache SHALL declare itself incompatible with a
reason, be documented as an exception, and run only when explicitly requested. No task in the default `build` or `check`
lifecycle SHALL use this exception.

#### Scenario: Run an exempt audit task

- **WHEN** a consumer runs an exempt task with configuration cache enabled
- **THEN** the task completes, the cache entry is discarded, and other builds still reuse the cache.
