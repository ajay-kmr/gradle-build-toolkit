# Spec Delta

## ADDED Requirements

### Requirement: Task aliases for all projects

The `settings` plugin SHALL let consumers define task aliases for all projects of a build. An alias SHALL run each of
its tasks in every project that has it. It MUST NOT replace an existing task.

#### Scenario: Modules with different tasks

- **WHEN** a shared alias runs `build` and `publish`, and only one of two Java modules has a `publish` task
- **THEN** both modules are built and that one is published.

#### Scenario: Project without any of the tasks

- **WHEN** a project has none of the tasks of a shared alias
- **THEN** the alias is not added to that project.

#### Scenario: Misspelled task

- **WHEN** a shared alias runs that names a task which no project has
- **THEN** the build fails and names the task.

#### Scenario: Alias of a project

- **WHEN** a project defines an alias with the name of a shared one
- **THEN** the project's own alias is used there.
