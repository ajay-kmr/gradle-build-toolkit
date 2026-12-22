# data-operations

Validates, merges and converts JSON and YAML files.

- **Plugin ID:** `dev.gradle.toolkit.data-operations` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** json-utils, yaml-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.data-operations'
}

tasks.register('mergeConfig', MergeData) {
    sources.from('config/base.yaml', 'config/local.json')
    outputFile = layout.buildDirectory.file('config.yaml')
}
```

## Tasks

| Task                  | What it does                                                                        |
|-----------------------|-------------------------------------------------------------------------------------|
| `ValidateData` (type) | Checks `sources` and reports every malformed file with line and column              |
| `MergeData` (type)    | Merges `sources` into `outputFile`; later files win                                 |
| `ConvertData` (type)  | Converts `source` to the format of `outputFile`, or formats it if both are the same |

## Limits and prerequisites

- YAML follows version 1.2: only `true` and `false` are booleans. An unquoted `yes`, `no`, `on` or `off` as a value is
  an
  error, because other tools read it as a boolean. Write `true` or `false`, or quote it if you mean text.
- `allowBooleanWords = true` on a task accepts these words as text and writes them in quotes. Helm takes the text `"no"`
  for true.
- The plugin registers no tasks. Register the types above yourself.
- The file extension decides the format: `.json`, `.yaml` or `.yml`. Other files are errors.
- Objects and mappings merge recursively. Lists and other values are replaced, not combined. YAML comments are lost.
- Duplicate keys are errors. A YAML file with several documents can be validated, but not merged or converted.
