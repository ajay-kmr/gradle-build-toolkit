# Multi-Repository Execution

## Purpose
Provide a reusable Gradle plugin that configures local repositories once and executes Gradle tasks, operating-system commands, and Git operations across them.

## Requirements

### Requirement: Repository registry
The plugin SHALL allow users to configure repositories by path alone or by a unique name and path. Relative paths SHALL resolve against a configurable base directory. A repository SHALL only need to be a Git repository or Gradle build when the requested operation requires it.

#### Scenario: Named and unnamed repositories
- GIVEN the plugin is applied
- WHEN a user configures `repository('core', '../core')` and `repository('../frontend')`
- THEN both repositories are registered and can be processed

### Requirement: Multi-repository Gradle task execution
The plugin SHALL execute configured Gradle tasks in each repository using that repository's Gradle Wrapper when present, otherwise the configured system Gradle executable. The plugin SHALL probe task availability before invoking each requested task.

#### Scenario: Missing task
- GIVEN a configured repository does not expose a requested task
- WHEN the Gradle operation is processed
- THEN the plugin SHALL emit a warning, mark the operation skipped, and continue according to the failure policy

#### Scenario: Probe failure
- GIVEN the target build cannot be configured during task probing
- WHEN the probe process exits unsuccessfully
- THEN the plugin SHALL report a failure and SHALL NOT misclassify it as a missing-task skip

#### Scenario: Task names and options
- GIVEN requested tasks and separate Gradle arguments
- WHEN the Gradle operation is processed
- THEN tasks SHALL be matched only by full name or path, arguments SHALL be passed unchanged, and options listed as tasks SHALL be rejected

#### Scenario: Missing task in an included build
- GIVEN a requested task path points into an included build that does not have the task
- WHEN the Gradle operation is processed
- THEN the plugin SHALL emit a warning and skip the task like any other missing task

#### Scenario: Console option
- GIVEN the Gradle arguments contain a console option
- WHEN the Gradle operation is processed
- THEN the plugin SHALL NOT add a console option of its own

#### Scenario: Excluded task that does not exist
- GIVEN the Gradle arguments exclude a task that a repository does not have
- WHEN the Gradle operation is processed
- THEN the plugin SHALL emit a warning and run the other tasks without that exclusion

#### Scenario: Options of a missing task
- GIVEN the last requested task is missing and the Gradle arguments contain task options
- WHEN the Gradle operation is processed
- THEN the plugin SHALL leave the options out with a warning and SHALL NOT pass them to another task

#### Scenario: Repeated task assignment
- GIVEN one gradle block assigns tasks twice
- WHEN the Gradle operation is processed
- THEN only the tasks of the last assignment SHALL run

### Requirement: Shell command execution
The plugin SHALL execute arbitrary shell commands with the repository as the working directory, capture standard output and standard error, enforce a configurable timeout, and report the exit code.

#### Scenario: Non-zero command exit
- GIVEN a command exits with a non-zero status
- WHEN the command finishes
- THEN the operation SHALL be marked failed with its exit code and diagnostic output

#### Scenario: Background process
- GIVEN a command exits and leaves a background process running
- WHEN the command finishes
- THEN the plugin SHALL continue without waiting for the background process

### Requirement: Git operations
The plugin SHALL support structured common Git operations and arbitrary raw Git commands. Structured Git operations SHALL invoke the native Git executable with argument lists rather than shell interpolation.

#### Scenario: Structured status
- GIVEN a configured repository is a Git working tree
- WHEN the status operation executes
- THEN native Git status output SHALL be captured and reported

#### Scenario: Directory inside another repository
- GIVEN a configured directory is not a Git repository but lies inside one
- WHEN a Git operation is processed
- THEN the operation SHALL fail and SHALL NOT affect the surrounding repository

#### Scenario: Unknown option
- GIVEN a structured Git operation sets an option that it does not support
- WHEN the build is configured
- THEN the plugin SHALL reject the option

#### Scenario: Nothing to stash
- GIVEN a stash operation saves nothing because the repository is clean
- WHEN a later stashPop operation of the same run is processed
- THEN the plugin SHALL skip it and SHALL NOT restore an older stash

#### Scenario: Nothing to commit
- GIVEN a repository has nothing to commit
- WHEN a structured commit operation is processed
- THEN the plugin SHALL skip it and SHALL go on with the next operation of the repository

### Requirement: Execution plans
The plugin SHALL support standalone operation tasks and named execution plans. A plan MAY select repositories by name and SHALL execute its operations in declaration order for each selected repository.

#### Scenario: Empty selection
- GIVEN a plan sets an empty list of repositories
- WHEN the plan executes
- THEN it SHALL run in no repository

#### Scenario: Repository-first plan
- GIVEN a plan selects repositories A and B and declares Gradle then Git operations
- WHEN the plan executes
- THEN both operations execute in A before processing B

#### Scenario: Repository order
- GIVEN a plan lists its repositories in another order than the registry
- WHEN the plan executes
- THEN it SHALL process them in the order of the plan

#### Scenario: Operation in the wrong block
- GIVEN a block contains an operation of another type
- WHEN the build is configured
- THEN the plugin SHALL reject it and name the right block

#### Scenario: Operations without a block
- GIVEN an operation is configured through a property such as `commands.command`
- WHEN the matching task executes
- THEN the operation SHALL run in declaration order with the operations from blocks

### Requirement: Sequential execution and failure policy
The plugin SHALL process repositories sequentially. A failed operation SHALL end processing of its repository. CONTINUE SHALL be the default policy and SHALL go on with the next repository. FAIL_FAST SHALL stop the whole run after the first failed operation. Skipped operations SHALL NOT trigger fail-fast by default.

#### Scenario: Continue after failure
- GIVEN repository A fails and policy is CONTINUE
- WHEN execution proceeds
- THEN the remaining operations of repository A SHALL be reported as skipped and subsequent repositories SHALL still be processed

#### Scenario: Several multi-repo tasks
- GIVEN two multi-repo tasks are requested in one build
- WHEN Gradle runs tasks in parallel
- THEN the plugin SHALL run only one of them at a time

#### Scenario: Interrupted run
- GIVEN the build is cancelled or the Gradle task times out
- WHEN an external process is running
- THEN the plugin SHALL stop that process and SHALL NOT start further operations

#### Scenario: Clean-up of a stopped process
- GIVEN an external process times out or is cancelled
- WHEN the plugin stops it
- THEN the plugin SHALL ask it to terminate and SHALL kill it only if it does not end within a grace period

### Requirement: Execution reporting
The plugin SHALL report repository identity, operation, status, relevant failure details, and a final aggregate summary.

#### Scenario: Secrets in command lines
- GIVEN a command line contains values of project or system properties or credentials in a URL
- WHEN the plugin logs the command line
- THEN it SHALL hide those values

### Requirement: Groovy-only public API
The plugin implementation and documented consumer DSL SHALL use Groovy. Kotlin implementation and Kotlin DSL support are out of scope.

### Requirement: Configuration-cache-conscious execution
External processes SHALL run during task execution. Task execution logic SHALL not depend on live Project model access. Configuration inputs SHALL be represented as Gradle task properties where practical.

#### Scenario: Unset provider
- GIVEN `execution.environment` or a Git option contains a provider without a value
- WHEN a build runs no multi-repo task
- THEN the build SHALL NOT fail because of it

#### Scenario: Execution settings from providers
- GIVEN the Gradle command, Git executable or failure policy is set to a provider
- WHEN a multi-repo task executes
- THEN the plugin SHALL use the value of the provider, or the default if it has none

#### Scenario: Verbose given as text
- GIVEN `execution.verbose` is set to the text `false`
- WHEN a multi-repo task executes
- THEN verbose mode SHALL be off
