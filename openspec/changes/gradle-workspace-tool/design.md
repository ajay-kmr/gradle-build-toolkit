# Design

## Context

The script publishes the toolkit to a workspace's local repository, so it runs before any toolkit plugin is available.

## Goals / Non-Goals

**Goals:** no project's name in the code; the behaviour of the original script.

**Non-Goals:** a Gradle plugin; projects without the toolkit; Windows without a Bash shell.

## Decisions

- **A script, not a plugin.** A plugin would have to be published before it could publish itself.
- **In this repository.** It uses `toolkitPublishUrl`, `testMaxParallelForks` and the path of the `settings` plugin,
  which change together with it. It uses the toolkit it is in, so there is no toolkit version to choose.
- **`workspace.conf` is required.** `clean-all` deletes a directory of the workspace, so the workspace is never guessed.
  The local repository must be a hidden directory directly in the workspace, which no listed repository can be.
- **Settings are read, not run as a script.**

## Risks / Trade-offs

- The toolkit has to be checked out before any command works, also `git clone` → documented.
