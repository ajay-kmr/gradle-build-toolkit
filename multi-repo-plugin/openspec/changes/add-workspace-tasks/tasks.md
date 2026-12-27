## 1. Implementation
- [x] 1.1 Add the `workspace` block, repository types and settings.
- [x] 1.2 Add the build tasks with parallel steps and summary tables.
- [x] 1.3 Add `statusAll`, `showConfig`, `cloneAll`, `gitAll` and `execAll`.
- [x] 1.4 Add `ServiceRunner` and `ForegroundJavaTask`.

## 2. Verification
- [x] 2.1 Add TestKit tests with stand-in repositories.
- [x] 2.2 Compare a build with that of `gradle-workspace.sh` on Linux.
- [ ] 2.3 Run the tasks on Windows and macOS.

## 3. Deprecation
- [x] 3.1 Mark `tools/gradle-workspace` as deprecated.
- [ ] 3.2 Remove it when nothing calls it.
