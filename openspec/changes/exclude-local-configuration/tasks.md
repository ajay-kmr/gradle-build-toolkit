# Tasks

## 1. Plugins

- [x] 1.1 Add the rule to `plugin-support` and use it in `java-application`, `maven-publishing` and `docker-conventions`;
  verify JAR, sources JAR, WAR, ZIP, TAR, `bootJar` and `bootWar`
- [x] 1.2 Filter the layers of Jib in `container-publishing`; verify both containerizing modes
- [x] 1.3 Verify that `bootRun` still uses the file
- [x] 1.4 Add the Gradle property `includeLocalConfiguration`; verify `bootJar`, `bootWar` and Jib with it
- [x] 1.5 Update the documentation

## 2. Verification

- [x] 2.1 Verify the full build and `openspec validate --all --strict`
