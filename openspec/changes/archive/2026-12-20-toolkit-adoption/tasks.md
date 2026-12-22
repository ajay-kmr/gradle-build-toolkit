# Tasks

## 1. Settings plugin

- [x] 1.1 Implement `settings` in `plugins/conventions`; verify with functional tests for every spec scenario
- [x] 1.2 Verify an outside multi-module build that resolves the published toolkit, with and without `build-cache`

## 2. Pipeline

- [x] 2.1 Add `Jenkinsfile` and `docs/jenkins.md`; verify with the Jenkins declarative linter

## 3. Libraries

- [x] 3.1 Update JGit, Jackson and Commons Compress; verify the tests of the libraries that wrap them
- [x] 3.2 Read a top-level YAML list as one document; verify with a one-item list and with several documents
- [x] 3.3 Read and write YAML 1.2 values; verify with tests for both scenarios and for `08`

## 4. Cleanup

- [x] 4.1 Remove `config/`, rename `openspec/README (2).md`, archive `implement-toolkit-plugins`

## 5. Verification

- [x] 5.1 Verify `./gradlew clean build` and `openspec validate --all --strict` pass
