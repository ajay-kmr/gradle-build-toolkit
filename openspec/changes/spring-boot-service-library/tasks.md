# Tasks

## 1. Plugin

- [x] 1.1 Add the module and plugin; verify the plugin defaults in a build without repository values
- [x] 1.2 Read Gradle properties; verify that they replace the defaults and that the build script replaces them
- [x] 1.3 Use rule files of `config/quality`; verify each of the three, and the bundled SpotBugs filter without one
- [x] 1.4 Add `spring-boot-service-application` on the same settings; verify an executable JAR, defaults and
  repository values
- [x] 1.5 Document the plugin, the catalog and the changelog

## 2. Verification

- [x] 2.1 Verify the module build with configuration cache
- [x] 2.2 Verify the full build
- [ ] 2.3 Verify `openspec validate --all --strict`
- [x] 2.4 Verify one consumer repository with the convention in place of its conventions script
