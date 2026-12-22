# java-library example

A library with tests, quality checks and API documentation. It is published to `build/repository` with an SBOM and a
provenance statement.

Run it from this directory with JDK 21 or later:

```bash
../../gradlew build publish
```

`settings.gradle` includes the toolkit from this repository, so nothing needs to be published first.
