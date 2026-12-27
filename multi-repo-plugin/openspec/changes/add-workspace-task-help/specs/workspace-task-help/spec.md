## ADDED Requirements

### Requirement: Help of a task
The help of each workspace task SHALL show its options with descriptions, and examples.

#### Scenario: Help
- WHEN `help --task gitAll` runs
- THEN it SHALL show the options of `gitAll` and at least one example

### Requirement: Help option after a task
The start scripts written by the task `wrapper` SHALL show the help of a task for `gradlew <task> --help`.

#### Scenario: Option after a task
- WHEN `gradlew gitAll --help` is called
- THEN it SHALL show the help of `gitAll`, and `gitAll` SHALL NOT run

#### Scenario: Option without a task
- WHEN `gradlew --help` is called
- THEN it SHALL show the options of Gradle
