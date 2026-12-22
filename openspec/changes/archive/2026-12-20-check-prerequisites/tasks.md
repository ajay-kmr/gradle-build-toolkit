# Tasks

## 1. Plugins

- [x] 1.1 `artifact-signing`: fail without a publishing plugin; verify enabled and disabled
- [x] 1.2 `properties-validator`: fail with rules but no files; verify both kinds of rule and an empty file tree
- [x] 1.3 `git-validation`: fail without rules; verify that each single rule is enough
- [x] 1.4 `license-header`: fail without a Java plugin; verify `check`, both tasks and that `help` still works

## 2. Verification

- [x] 2.1 Verify the full build, the `java-library` example and `openspec validate --all --strict`
