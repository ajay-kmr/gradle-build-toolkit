# Plugin implementation strategy

Every capability must be classified before implementation:

| Strategy                  | Use when                                              |
|---------------------------|-------------------------------------------------------|
| `EXISTING_PLUGIN_WRAPPER` | A mature Gradle plugin already solves the problem     |
| `EXISTING_TOOL_WRAPPER`   | A mature CLI tool is the right execution engine       |
| `JAVA_LIBRARY_ADAPTER`    | A Java library provides the underlying functionality  |
| `CUSTOM_ADAPTER`          | Custom orchestration is needed around shared adapters |
| `GRADLE_CORE_EXTENSION`   | Gradle already provides the capability                |
| `CUSTOM_IMPLEMENTATION`   | No suitable existing implementation exists            |
| `COMPOSITE_PLUGIN`        | Existing toolkit plugins should be composed           |

## Review checklist

- Search for existing Gradle plugins and Java libraries.
- Review maintenance activity, release cadence, license and security posture.
- Confirm Gradle/JDK compatibility and configuration-cache behavior.
- Define a stable toolkit-facing API.
- Keep upstream implementation types internal.
- Document why custom code is necessary.
- Add unit and TestKit functional tests.
