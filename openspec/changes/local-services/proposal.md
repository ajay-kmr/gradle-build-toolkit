# Proposal

## Why

A developer runs several programs of a project at once: a backend, a frontend, a worker. MEDHARYX has tasks to start,
stop and show them. Other projects need the same, and only the programs, ports and checks differ.

## What Changes

- New plugin `local-services` with the tasks `startLocal`, `stopLocal`, `statusLocal`, and a start and a stop task for
  each service.
- `process-utils` gets the implementation as `LocalServices`, so that a project can compute its services at the start.
- `ForegroundJavaTask` moves from `multi-repo-plugin` to `local-services`.
- The catalog has 60 plugin modules.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `utility-plugins`: starts, stops and shows local services.
- `plugin-catalog`: 60 modules.

## Impact

- **Code:** a new module `plugins/utilities/local-services`; `process-utils`; `multi-repo-plugin`.
- **Consumers:** `medharyx-dev-toolkit` uses the plugin instead of its own code. Who uses `ForegroundJavaTask` has to apply
  `local-services` and change the import.
