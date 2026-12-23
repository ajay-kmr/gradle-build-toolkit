# Design

## Context

JUnit tags select tests, and Gradle can filter by them. The toolkit has no task that does.

## Goals / Non-Goals

**Goals:** one command for each speed; every test class in exactly one of the four tasks.

**Non-Goals:** measuring the time or setting the tags; changing what `check` runs.

## Decisions

- **Fast tests have no tag**, so a new test class runs in `fastTest` until somebody finds it slow.
- **The slowest tag counts.** JUnit tags are inherited, so a subclass can have two. Each task excludes the slower tags.
- **A task without matching tests passes**, because a repository need not have tests of every speed.

## Risks / Trade-offs

- Tags become wrong as tests change → they only choose the task; `test` still runs everything.
