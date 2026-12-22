# readme-generator

Generates a README from a template.

- **Plugin ID:** `dev.gradle.toolkit.readme-generator` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** Template utilities
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.readme-generator'
}

readmeGenerator {
    values.put('owner', 'payments-team')
}
```

## Configuration

In the `readmeGenerator` block:

| Property   | Type                    | Default                                              | Meaning                                               |
|------------|-------------------------|------------------------------------------------------|-------------------------------------------------------|
| `template` | File                    | `README.template.md`                                 | Template with placeholders such as `{{project.name}}` |
| `values`   | Map of String to String | `project.name`, `.group`, `.version`, `.description` | Values by placeholder name                            |

## Tasks

| Task             | What it does                                               |
|------------------|------------------------------------------------------------|
| `generateReadme` | Writes `build/readme/README.md`                            |
| `updateReadme`   | Replaces the project's `README.md` with the generated file |

## Limits and prerequisites

- Use `values.put(...)` to add a value; assigning `values` replaces the defaults.
- A placeholder without a value is an error.
