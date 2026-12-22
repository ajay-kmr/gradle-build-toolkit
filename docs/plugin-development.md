# Plugin development guide

- Use only Java features of `toolkitJavaVersion`, which is set in `gradle.properties`.
- Use Groovy DSL for build scripts.
- Prefer typed `DefaultTask` subclasses for non-trivial tasks.
- Model configuration with managed Gradle properties.
- Declare task inputs and outputs.
- Use `Provider` APIs and avoid eager reads.
- Run external processes with `process-utils`, only from task actions. It handles timeouts, child processes and exit
  codes.
- Do not perform I/O in `Plugin.apply`.
- Apply other toolkit plugins by class, not by ID, because IDs depend on `toolkitGroup`.
- Add TestKit tests for plugin application, task behavior and configuration cache.
- Use a wrapper/adapter when mature upstream functionality exists.
