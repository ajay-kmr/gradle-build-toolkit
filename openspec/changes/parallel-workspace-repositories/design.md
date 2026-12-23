# Design

## Context

Each repository is a Gradle build of its own, so Gradle cannot run them in parallel. The tool is a Bash script.

## Goals / Non-Goals

**Goals:** a shorter run without configuration, and no more load from tests than before.

**Non-Goals:** `git` and `exec` in parallel; running several commands of the tool at once.

## Decisions

- **Dependencies from the Gradle files**, by the names of the listed repositories, instead of a second list that has to
  be kept true. A name in a comment only makes a repository wait.
- **Only repositories listed before can be needed**, so there are no cycles and the list keeps its meaning.
- **Needs count through repositories that are not selected** with `WORKSPACE_ONLY`.
- **Test JVMs are shared**, so that the number of JVMs with a large heap does not grow with `WORKSPACE_JOBS`.
- **Running repositories are finished after a failure**: ending Gradle while it publishes could leave half an artifact.

## Risks / Trade-offs

- A dependency that no Gradle file names is not seen → `WORKSPACE_JOBS=1` keeps the listed order.
