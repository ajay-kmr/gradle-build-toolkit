# Multi-Repository Execution Gradle Plugin

A Groovy-based Gradle plugin for sequentially running Gradle tasks, shell commands and Git operations across a
configured set of local repositories. This component is intended to be copied into `gradle-build-toolkit`.

## Coordinates

- Plugin ID: `dev.gradle.toolkit.multi-repo`
- Group: `dev.gradle.toolkit`
- Version: `0.1.0-SNAPSHOT`
- Implementation and public DSL: Groovy only
- Plugin bytecode target: Java 21
- Suggested minimum Gradle version: 8.5 (validate against the actual Gradle versions supported by the toolkit before
  publishing)

## Consumer example

```groovy
plugins {
    id 'dev.gradle.toolkit.multi-repo'
}

multiRepo {
    baseDirectory = rootProject.projectDir

    repositories {
        repository('core', '../core')
        repository('api', '../api')
        repository('../frontend') // path-only; generated repository name
    }

    execution {
        failurePolicy = 'CONTINUE' // or 'FAIL_FAST'
        verbose = false
        commandTimeoutSeconds = 900
        gradleCommand = 'gradle'  // fallback when a repository has no Wrapper
        gitExecutable = 'git'
        environment = [CI: 'true'] // inherited by Gradle, shell and Git child processes
    }

    gradle {
        tasks = ['clean', 'build', 'test']
        arguments = ['--stacktrace'] // optional; Gradle options go here, not in tasks
    }

    commands {
        command 'npm ci'
        command 'npm run build'
    }

    git {
        status()
        fetch { prune = true }
        checkout { branch = 'develop' }
        pull { branch = 'develop' }
        // Other operations: push, createBranch, deleteBranch, merge, rebase,
        // commit, stash, stashPop, reset, log, currentBranch, remotes.
    }

    gitCommands {
        command 'git submodule update --init --recursive'
    }

    plans {
        plan('verify') {
            repositories = ['core', 'api']
            gradle { tasks = ['clean', 'build', 'test'] }
            git { status() }
        }
    }
}
```

## Tasks

```shell
./gradlew multiRepoGradle
./gradlew multiRepoCommand
./gradlew multiRepoGit
./gradlew multiRepoGitCommand
./gradlew multiRepoRun
./gradlew multiRepoPlanVerify
```

`multiRepoRun` executes the configured operation groups in the order their DSL blocks are declared, repository by
repository. Each repository receives all configured operations before the next repository is processed. Standalone tasks
execute only their corresponding operation type. Plan-specific tasks execute only that plan.

## Workspace tasks

With a `workspace` block the plugin also builds repositories that lie side by side in one directory, in dependency
order.

```groovy
multiRepo {
    workspace {
        group = 'com.example'                 // the Maven group of the repositories
        directory = '..'                      // default: the directory above this build
        repositoryList = 'repositories.conf'  // default
        settingsFile = 'workspace.local.conf' // default; Git should ignore it
        localRepository = '.repository'       // default; a hidden directory in the workspace
        runTask = 'bootRun'                   // default; starts the service
        buildTool {                           // optional: a build whose plugins the repositories use, published first
            directory = '../gradle-build-toolkit'
            publishUrlProperty = 'toolkitPublishUrl'
            publishedAs = 'com.example:some-plugin'
        }
    }
}
```

`repositories.conf` has a line `name type` for each repository, each after everything it depends on:

| Type             | What is done                                                              |
|------------------|---------------------------------------------------------------------------|
| `bom`, `library` | Built and published to the local repository                               |
| `service`        | Built, published, and started by `runApp`                                 |
| `tool`           | A Gradle build that publishes nothing: `check`                            |
| `script`         | `bash checks.sh`, the only type that needs Bash                           |
| `checks`         | Tests over all the others, last, with `-PworkspaceDir`                    |
| `other`          | Only `statusAll`, `cloneAll`, `execAll`, `gitAll` and the other Git tasks |

| Task                                                      | Purpose                                                             |
|-----------------------------------------------------------|---------------------------------------------------------------------|
| `buildAll`, `testAll`, `checkAll`                         | Build, test, or run only the checks                                 |
| `installAll`                                              | Package and publish, without tests                                  |
| `cleanAll [--local-repository]`                           | Clean, and delete the local repository                              |
| `runApp [--args="..."]`                                   | Start the service                                                   |
| `statusAll`, `showConfig`                                 | Branch and version of each repository; the settings in use          |
| `cloneAll [--url=...]`                                    | Clone the repositories that are missing                             |
| `gitAll --args="..."`                                     | A Git command in each repository; `{name}` is its name              |
| `pullAll [--branch=main]`, `pushAll [--branch=feature/x]` | `git pull`, `git push`; with a branch, that one of `origin`         |
| `switchAll --branch=main`, `checkoutAll --branch=main`    | Change the branch                                                   |
| `branchAll --branch=feature/x`                            | Create a branch and stay on the current one                         |
| `addAll`                                                  | `git add --all`                                                     |
| `commitAll --message="..."`                               | Commit what is staged; repositories with nothing staged are skipped |
| `execAll --command="..."`                                 | A shell line in each repository: `/bin/sh`, or `cmd.exe` on Windows |

- `./gradlew help --task gitAll` shows the options of a task with examples.
- `./gradlew gitAll --help` shows the same, once `./gradlew wrapper` has run in the build that has the `workspace`
  block. Gradle answers `--help` before it loads any plugin, so the plugin adds this to `gradlew` and `gradlew.bat` when
  the task `wrapper` writes them. In `gradlew.bat`, `--help` must come right after the task.
- Options of the build tasks: `--only`, `--jobs`, `--test-forks`, `--gradle-args`, `--fresh`.
- `-P` properties, `--offline`, `--refresh-dependencies`, `--info`, `--debug` and `--stacktrace` are passed on.
- An option wins over the environment (`WORKSPACE_ONLY`, `WORKSPACE_JOBS`, `WORKSPACE_TEST_FORKS`, `WORKSPACE_GIT_URL`),
  and the environment over the settings file.
- An unknown name in `--only` fails before anything is built.

### Git in all repositories

```bash
./gradlew switchAll --branch=main                     # change the branch; checkoutAll does the same
./gradlew pullAll --branch=main                       # pull main of origin
./gradlew pullAll                                     # pull the current branch
./gradlew branchAll --branch=feature/x                # create a branch and stay on the current one
./gradlew switchAll --branch=feature/x                # change to it
./gradlew addAll                                      # stage all changes
./gradlew commitAll --message="Describe the change"   # commit what is staged
./gradlew pushAll                                     # push the current branch
./gradlew pushAll --branch=feature/x                  # push that branch to origin
./gradlew pullAll --branch=main --only=core,docs      # only some repositories
./gradlew gitAll --args="pull --ff-only"              # any other Git command, or with options
```

- `pullAll --branch=main` pulls `main` into the branch a repository is on. Run `switchAll --branch=main` first to update
  `main` itself.
- `pullAll` without `--branch` skips a branch that has no upstream. `pushAll` without `--branch` sets the upstream of a
  new branch; with `--branch` it does not.
- `pullAll` and `pushAll` skip a repository without a remote. With `--branch`, the remote must be named `origin`.
- A failure in one repository does not stop the others. The task ends with a table of `OK`, `FAILED` and `SKIPPED`, and
  fails if any repository failed.

To start, stop and show the services of a project on this machine, see the plugin
[local-services](../plugins/utilities/local-services/README.md).

### Moving from gradle-workspace.sh

| Script                            | Task                                                         |
|-----------------------------------|--------------------------------------------------------------|
| `build`, `test`, `check`, `clean` | `buildAll`, `testAll`, `checkAll`, `cleanAll`                |
| `clean-all`                       | `cleanAll --local-repository`                                |
| `run`, `status`, `config`         | `runApp`, `statusAll`, `showConfig`                          |
| `config set`                      | A line in the settings file                                  |
| `git clone <url>`                 | `cloneAll --url=<url>`                                       |
| `git <command>`, `exec <command>` | `gitAll --args="<command>"`, `execAll --command="<command>"` |

`repositories.conf` stays as it is. The settings of `workspace.conf` go into the `workspace` block.

## Behavior

- Relative repository paths resolve against `baseDirectory` (default: the applying build's root directory).
- Both named and path-only repository declarations are supported.
- The target repository's Gradle Wrapper is preferred; the configured system Gradle command is the fallback.
- Gradle tasks are pre-checked through a temporary init script before actual invocation. Missing tasks are warned and
  skipped. A failed probe/build configuration is reported as a failure, not a missing-task skip.
- Shell commands run through `/bin/sh -c` on Unix-like systems or `cmd.exe /s /c` on Windows.
- Structured Git operations and raw Git commands invoke native Git directly. Raw Git command parsing supports
  whitespace-delimited arguments and single/double quoted arguments; it is not a shell parser.
- Tasks are matched by full name or path (`build`, `core:build`, `:core:build`), never by abbreviation, so a missing
  task cannot select a similar one. Tasks from rules such as `cleanTest` and tasks of included builds are supported. The
  check looks into included builds through an internal Gradle API; if that is not available, Gradle itself reports a
  missing task there as a failure.
- An exclusion such as `-x test` is left out with a warning in repositories that do not have the task.
- Options of a task, such as `--tests`, belong to the last task of the block. If a repository does not have that task,
  they are left out with a warning.
- `arguments` follow the tasks on the command line of every Gradle invocation of that block. Options in `tasks` are
  rejected.
- A second `tasks = [...]` in one `gradle` block replaces the first. Use separate blocks to add operations.
- Operations can also be configured without a block, such as `commands.command 'npm ci'`.
- A plan runs its `repositories` in the order in which it lists them. Without `repositories` it runs in all of them; an
  empty list runs in none.
- Git operations fail in a directory that is not a repository itself. They never use a repository around it.
- A value set on a task, such as `tasks.named('multiRepoGit') { failurePolicy = 'FAIL_FAST' }`, wins over the
  `multiRepo` block.
- Of very long output, only the end is kept for failure reports.
- Unknown options of structured Git operations are rejected. Use `gitCommands` for anything they do not cover.
- `commit` is skipped in a repository that has nothing to commit, and its later operations still run.
- `stashPop()` is skipped when the matching `stash()` of the same run saved nothing, so an older stash is not restored.
- Git variables that point to a repository, such as `GIT_DIR` and `GIT_INDEX_FILE`, are not passed on, so the plugin can
  run from a Git hook.
- Only one multi-repo task runs at a time. If the order of several tasks matters, use a plan or `mustRunAfter`.
- Cancelling the build or reaching a Gradle task `timeout` stops the current process and starts nothing else.
- Commands get no standard input. A process that a command leaves in the background keeps running, but its output is no
  longer shown.
- Inside `multiRepo { }`, `gradle` is the plugin's block. Use `project.gradle` for Gradle itself.
- A failed operation ends its repository, because later operations usually depend on earlier ones. `CONTINUE`, the
  default failure policy, goes on with the next repository; `FAIL_FAST` stops the whole run. Skipped operations do not
  trigger fail-fast.
- `execution.environment` adds environment variables to child processes. A provider without a value, here or in a Git
  option, fails only the multi-repo tasks that need it, not other tasks of the build.
- Logged command lines hide the values of `-P` and `-D` options and credentials in URLs. Other parts of a command and
  the output of commands are logged as they are, so pass secrets through `execution.environment`.
- `execution.verbose` accepts a boolean, the text `true` or `false`, or a provider of either. `gradleCommand`,
  `gitExecutable` and `failurePolicy` accept text or a provider. An unset provider means the default.
- An operation in the wrong block, such as `status()` in `commands`, is rejected when the build is configured.
- Each process has a configurable timeout. A process that times out or is cancelled gets 5 seconds to clean up, such as
  removing Git lock files, before it is killed. Standard output and standard error are captured; verbose mode streams
  output to the Gradle log.
- Git operations can change repository state. Review commands before executing them across multiple repositories.

## Add to gradle-build-toolkit

Copy this `multi-repo-plugin` directory into the root of `gradle-build-toolkit`, then add the following to the toolkit
root `settings.gradle` if it uses explicit subproject includes:

```groovy
include 'multi-repo-plugin'
```

The module uses the toolkit's `toolkit.plugin` convention for its Java version, repositories, group, version, tests and
publishing, so it builds only as part of the toolkit.

## OpenSpec

The `openspec/` directory contains the capability specification and the initial change proposal, design, and task list.
The OpenSpec CLI is not bundled; install/use it separately to validate and continue the change.

## Validation status

The build and the TestKit suite, including configuration-cache reuse, pass on Linux with Gradle 9.9.4 and Java 21. Older
Gradle versions and Windows have not been tested. The remaining work is tracked in
`openspec/changes/add-multi-repository-execution/tasks.md`.

## Build and test

Build this component with the Gradle wrapper from the toolkit root:

```shell
./gradlew :multi-repo-plugin:build
./gradlew :multi-repo-plugin:test
```
