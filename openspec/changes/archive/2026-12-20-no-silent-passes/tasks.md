# Tasks

## 1. Checks

- [x] 1.1 `test-coverage`: enforce the minimum without tests; verify with code and with interfaces only
- [x] 1.2 `dependency-locking`: warn without a lock file and reject unknown names; verify both, and silence without Java
- [x] 1.3 `dependency-policy`: reject patterns that match nothing; verify several wrong forms

## 2. YAML

- [x] 2.1 Find ambiguous words in `yaml-utils`; verify keys, quotes, tags, aliases and several documents
- [x] 2.2 Reject them in `data-operations` and `environment-config`; verify the positions and the opt-out

## 3. Verification

- [x] 3.1 Verify `./gradlew clean build`, the examples and `openspec validate --all --strict`
