# Proposal

## Why

Teams want short names for the tasks they run often, and developers who come from Maven expect `install` or `verify` to
work.

## What Changes

- Add the plugin `task-aliases`: consumers define aliases for one or more tasks.
- It predefines aliases for the Maven phases, which can be replaced or switched off.
- `java-application` and `java-library` include it, and with them the Spring Boot conventions.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `build-plugins`: task aliases.
- `convention-plugins`: the Java conventions include them.
- `plugin-catalog`: the catalog grows to 56 plugins.

## Impact

Projects with a Java or Spring Boot convention get up to eight more tasks. Their own tasks of the same names are kept.
