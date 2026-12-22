# Design

## Decisions

- **The convention names no product.** It fixes property names and file locations; the repository supplies the
  values. A product's pins and rules stay in its repositories.
- **Order of a value: build script, Gradle property, plugin.** The plugin sets the Gradle property as the convention
  of an extension property, so a value in the build script still wins.
- **Tool versions and the report level default to those of `code-quality` and `static-analysis`**, so the toolkit has
  one default for each.
- **Checkstyle and PMD rules fall back to the rules bundled in `code-quality`.** The convention sets the repository's
  file only if it exists. The check runs when `code-quality` reads the value, not when the plugin is applied.
- **SpotBugs needs a file, so a task supplies the filter.** `spotbugsExcludeFilter` copies the repository's filter or
  the bundled one to the build directory. No file is read or written while configuring.
- **Version pins are a list, `forcedVersions`.** Naming one property per library would put a product's libraries into
  the plugin.
- **The settings live in the convention, not in the focused plugins.** No other consumer needs them yet. They can move
  down when one does.

- **One class holds the settings for both conventions.** `ServiceConventions` is in the library module, and the
  application module depends on it. Each plugin applies its own base convention first.
- **The application convention adds no `integration-test` or `dependency-security`.** One consumer needs them; it
  applies them itself.

## Risks

- The property names (`javaVersion`, `testHeap`) have no prefix, so a repository may use one for something else. They
  match the names the first consumer already uses.
