# Proposal

## Why

In a service with many tests, a few slow classes take most of the time. Developers need a way to run the quick tests
alone, without a copy of the same tasks in every repository.

## What Changes

- The service conventions add `fastTest`, `mediumTest`, `slowTest` and `verySlowTest`. They choose test classes by the
  JUnit tags `medium`, `slow` and `very-slow`; a class without one of them is fast.
- `test`, `check` and `build` stay as they are and run all tests.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `convention-plugins`: the Spring Boot service conventions run tests by speed.

## Impact

Consumers of `spring-boot-service-library` and `spring-boot-service-application` get four more tasks. A consumer that
already has a task with one of these names has to rename it.
