# Design: Multi-Repository Execution

## Decisions
- Implementation language and public DSL: Groovy only.
- Plugin ID: `dev.gradle.toolkit.multi-repo`; package: `dev.gradle.toolkit.multirepo`.
- Repository registry accepts both `(name, path)` and path-only forms.
- Operation definitions are encoded as JSON strings on Gradle task input properties.
- Tasks share one execution orchestrator; adapters dispatch Gradle, shell, structured Git, and raw Git operations.
- A shared build service lets only one multi-repo task run at a time.
- Repositories are processed sequentially, repository-first, and operations execute in DSL declaration order.
- Gradle tasks are probed in a separate wrapper invocation using a temporary init script before actual execution.
- Native Git is invoked through ProcessBuilder. Shell commands use the platform shell because arbitrary shell syntax is explicitly supported.
- A failed operation ends its repository. CONTINUE is the default failure policy and goes on with the next repository; FAIL_FAST stops the run.

## Components
- `MultiRepoPlugin`: extension and task registration.
- `MultiRepoExtension`: Groovy DSL configuration model.
- `MultiRepoExecutionTask`: Gradle task boundary with declared input properties.
- `ExecutionOrchestrator`: repository/operation iteration and aggregation.
- `ProcessRunner`: process lifecycle, timeout, output capture.
- `GradleTaskExecutor`: wrapper resolution, task probe and invocation.
- `GitExecutor`: structured Git argument mapping.

## Constraints and risks
- Task probing adds a Gradle invocation and configures the target build before actual task execution.
- Task probing requires target build configuration to succeed and the init script to write which requested tasks exist.
- The first version is sequential; parallel execution is deferred.
- Raw Git argument parsing is a small quote-aware tokenizer, not a shell parser; shell expansion and pipelines are not supported for raw Git operations.
- Configuration-cache compatibility must be verified with TestKit on the supported Gradle matrix.
- A timeout is enforced per external process; process descendants are terminated when a timeout occurs.
