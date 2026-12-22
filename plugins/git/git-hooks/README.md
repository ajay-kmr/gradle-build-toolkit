# git-hooks

Installs Git hooks on request.

- **Plugin ID:** `dev.gradle.toolkit.git-hooks` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** git-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.git-hooks'
}

gitHooks {
    hooks = ['pre-push': './gradlew check']
}
```

## Configuration

In the `gitHooks` block:

| Property              | Type                    | Default           | Meaning                                                 |
|-----------------------|-------------------------|-------------------|---------------------------------------------------------|
| `hooks`               | Map of String to String | empty             | Shell commands by hook name, such as `pre-commit`       |
| `overwriteExisting`   | Boolean                 | `false`           | Whether to replace hooks that this plugin did not write |
| `repositoryDirectory` | Directory               | project directory | A directory inside the repository                       |

## Tasks

| Task              | What it does                     |
|-------------------|----------------------------------|
| `installGitHooks` | Writes the hooks into this clone |

## Limits and prerequisites

- Each developer runs `installGitHooks` once per clone. Linked worktrees share hooks, and `core.hooksPath` is respected.
- Hooks run with `/bin/sh`, which Git for Windows also provides.
