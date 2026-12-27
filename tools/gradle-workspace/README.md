# gradle-workspace

> **Deprecated.** Use the workspace tasks of [multi-repo-plugin](../../multi-repo-plugin/README.md#workspace-tasks): they do
> the same on Linux, macOS and Windows without Bash, and read the same `repositories.conf`. This script gets no new
> features and will be removed. See [Moving from gradle-workspace.sh](../../multi-repo-plugin/README.md#moving-from-gradle-workspacesh).

Builds, tests and runs many Gradle repositories, side by side in one directory, as one workspace. It publishes this
toolkit to the workspace's local Maven repository first, then goes through the repositories in dependency order. It
also runs a Git command, or any other, in all of them.

It is a shell script and not a plugin, because it publishes the toolkit's plugins before any build can use them. It
always uses the toolkit checkout that it is in.

## Requirements

- Bash 4.4 or later with the GNU tools, and Git
- JDK 21 or later
- Repositories that read their plugins and dependencies from the local repository, each with its own Gradle Wrapper and
  Groovy build files

## Set up a workspace

1. Copy `workspace.conf.example` to `workspace.conf` in the workspace directory, and set `GROUP`.
2. Copy `repositories.conf.example` to `repositories.conf` next to it, and list the repositories.
3. Run it from the workspace, or any directory in it:

```bash
/path/to/gradle-build-toolkit/tools/gradle-workspace/gradle-workspace.sh build
```

The two files can also be in a repository of their own. Give both directories then:

```bash
gradle-workspace.sh --workspace /path/to/workspace --config /path/to/workspace/my-build-scripts build
```

A project can put that line in a small script of its own. If the script sets `WORKSPACE_COMMAND` to its name, the help
text shows that name.

### workspace.conf

| Name               | Default       | Meaning                                                                         |
|--------------------|---------------|---------------------------------------------------------------------------------|
| `GROUP`            | none          | The Maven group of the repositories. Required.                                  |
| `LOCAL_REPOSITORY` | `.repository` | A hidden directory directly in the workspace. **`clean-all` deletes it.**       |
| `RUN_TASK`         | `bootRun`     | The Gradle task with which `run` starts the service                             |

### repositories.conf

One line for each repository, `<directory> <type>`, each after everything it depends on:

| Type      | What happens                                                                                              |
|-----------|-----------------------------------------------------------------------------------------------------------|
| `bom`     | Publishes dependency versions. `test` runs its `check`.                                                   |
| `library` | Built, tested and published. The artifact has the name of the directory.                                  |
| `service` | The same, and started by `run`. Optional; `run` starts the first one.                                     |
| `script`  | Not a Gradle build: its `checks.sh` is run, with `WORKSPACE_REPOSITORY` set to the local repository.      |
| `checks`  | Tests over all repositories: its `test` is run with `-PworkspaceDir=<workspace>`.                         |
| `other`   | Not built. Included in `status`, `git` and `exec`.                                                        |

## Commands

`build`, `test`, `check`, `run`, `clean`, `clean-all`, `status`, `config`, `git` and `exec`. Run the script without
arguments for what each does, its options and examples.

## Repositories at the same time

`build`, `test`, `check` and `clean` run Gradle in several repositories at the same time, one Gradle for each.

- A repository waits for those listed before it that its Gradle files (`*.gradle`, `*.gradle.kts`, `*.toml`) name, and
  for what those need. A name in a comment counts too: at worst a repository waits when it need not.
- Every repository waits for a `bom` listed before it. A `script` waits for all Gradle repositories before it, and
  `checks` for everything before it. `clean` needs no order.
- `WORKSPACE_JOBS` sets how many run at once. The default is half the processors, but at most one for each 6 GB of
  memory. `WORKSPACE_JOBS=1` runs them one after another and shows the output as it comes.
- Repositories that run at the same time share the test JVMs of one: half the processors divided by `WORKSPACE_JOBS`,
  at least 1 each. One that runs alone gets all. `WORKSPACE_TEST_FORKS` or `testMaxParallelForks` in the repository's
  `gradle.properties` wins.
- The output of a repository is shown when it ends. Until then it is in the file named when it starts.
- After a failure nothing new starts, and what is running is finished. Ctrl+C ends everything that runs.

`git` and `exec` go through the repositories one after another.

## Settings

`WORKSPACE_ONLY`, `WORKSPACE_GIT_URL`, `WORKSPACE_JOBS`, `WORKSPACE_TEST_FORKS`, `WORKSPACE_TOOLKIT_DIR` and `JAVA_HOME` are environment
variables. `config set <NAME> <value>` keeps one for every run, in `workspace.local.conf` next to `workspace.conf`. Add
that file to `.gitignore`. The environment wins over the file.

`WORKSPACE_TOOLKIT_DIR` is for a project's own script, which has to find the toolkit. This script does not use it.

## Test

```bash
./test.sh
```

It runs the script in a temporary workspace, with stand-ins for Gradle.
