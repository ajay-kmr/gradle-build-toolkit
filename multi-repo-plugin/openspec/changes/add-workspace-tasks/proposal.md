## Why
`tools/gradle-workspace` needs Bash and GNU tools, so workspaces cannot be built on Windows without Git Bash.

## What Changes
- Add a `workspace` block and the tasks `buildAll`, `installAll`, `testAll`, `checkAll`, `cleanAll`, `runApp`, `statusAll`, `showConfig`, `cloneAll`, `gitAll` and `execAll`.
- Add the task type `ForegroundJavaTask`, and `ServiceRunner` to `process-utils`.
- Deprecate `tools/gradle-workspace`.

## Capabilities
### New Capabilities
- `workspace-tasks`: build and maintain repositories side by side in dependency order.

## Impact
Existing plans and operations are unchanged. Repositories of type `script` still need Bash for their `checks.sh`.
