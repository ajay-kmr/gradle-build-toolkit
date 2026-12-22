# ci-cd-integration example

Everything a delivery pipeline keeps next to the artifacts: Git, build and artifact metadata, an SBOM, an unsigned
provenance statement and task timings.

Run it from this directory with JDK 21 or later:

```bash
../../gradlew pipeline
```

`settings.gradle` includes the toolkit from this repository, so nothing needs to be published first.
