# Proposal

## Why

`task-aliases` has a fixed list of Maven phases in its code. Which names a team wants is its own decision, whether they
come
from Maven, another tool or nowhere else.

## What Changes

- **BREAKING** Remove the predefined aliases and `mavenAliases`. All aliases come from the configuration.
- The check for something to publish applies to every alias that includes `publish`, whatever its name.
- The Maven mapping becomes an example in the README and in `java-application`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `build-plugins`: aliases are only those that the consumer defines.
- `convention-plugins`: the conventions include the plugin but define no aliases.

## Impact

Projects that relied on a predefined name have to define it. Nothing is released yet.
