## ADDED Requirements

### Requirement: Repository registry
The plugin SHALL allow users to configure repositories by path alone or by a unique name and path. Relative paths SHALL resolve against a configurable base directory. A repository SHALL only need to be a Git repository or Gradle build when the requested operation requires it.

#### Scenario: Named and unnamed repositories
- GIVEN the plugin is applied
- WHEN a user configures `repository('core', '../core')` and `repository('../frontend')`
- THEN both repositories are registered and can be processed

### Requirement: Multi-repository Gradle task execution
The plugin SHALL execute configured Gradle tasks in each repository using that repository's Gradle Wrapper when present, otherwise the configured system Gradle executable. The plugin SHALL probe task availability before invoking requested tasks. Multiple available tasks in one configured task group SHOULD be invoked together after a single pre-check.

#### Scenario: Missing task
- GIVEN a configured repository does not expose a requested task
- WHEN the Gradle operation is processed
- THEN the plugin SHALL emit a warning, mark the task skipped, and continue according to the failure policy

#### Scenario: Probe failure
- GIVEN the target build cannot be configured during task probing
- WHEN the probe process exits unsuccessfully
- THEN the plugin SHALL report a failure and SHALL NOT misclassify it as a missing-task skip

#### Scenario: Task names and options
- GIVEN requested tasks and separate Gradle arguments
- WHEN the Gradle operation is processed
- THEN tasks SHALL be matched only by full name or path, arguments SHALL be passed unchanged, and options listed as tasks SHALL be rejected

### Requirement: Shell command execution
The plugin SHALL execute arbitrary shell commands with the repository as the working directory, capture standard output and standard error, enforce a configurable timeout, and report the exit code. Configured environment variables SHALL be inherited by child processes.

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

### Requirement: Execution reporting
The plugin SHALL report repository identity, operation, status, relevant failure details, and a final aggregate summary.

### Requirement: Groovy-only public API
The plugin implementation and documented consumer DSL SHALL use Groovy. Kotlin implementation and Kotlin DSL support are out of scope.
