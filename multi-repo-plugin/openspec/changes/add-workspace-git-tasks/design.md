## Context
Gradle reads words after a task name as further tasks, and `-m` as its own option `--dry-run`. `gitAll commit -m "Message"` is not possible.

## Decisions
- One task for each command, with the options `--branch` and `--message`. They use the code of `gitAll`, so skipping and the summary are the same.
- `commitAll` skips a repository with nothing staged: usually only some repositories have changes.
- A branch that starts with `-` is refused, so that it cannot become an option of Git.
