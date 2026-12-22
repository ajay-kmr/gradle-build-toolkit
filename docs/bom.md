# Enforcing a BOM

A BOM is a published list of approved dependency versions. The toolkit adds yours to every Java project of a build, and
fails `check` if a project does not follow it.

## 1. Publish the BOM

Keep it in a repository of its own, because approved versions change more often than the toolkit.
[`examples/company-bom`](../examples/company-bom) is a complete build:

```groovy
dependencies {
    api platform('org.springframework.boot:spring-boot-dependencies:4.2.1')
    constraints {
        api 'com.google.guava:guava:33.4.0-jre'
    }
}
```

Import the Spring Boot BOM if any project uses the Spring Boot conventions. Otherwise, their starters are reported as
not
listed. If the BOM and one it imports set the same module, Gradle takes the higher version, and the check accepts
either.

## 2. Use it

```groovy
// settings.gradle
toolkitSettings {
    bom = 'com.example:company-bom:1.0.0'
}
```

Dependencies then need no version:

```groovy
// build.gradle
dependencies {
    implementation 'com.google.guava:guava'
}
```

## What the check does

| Situation                                                                     | Result                                       |
|-------------------------------------------------------------------------------|----------------------------------------------|
| A project declares a version for a module of the BOM, even the same one       | error                                        |
| Another library or a forced version changes a version of the BOM              | error that names the library                 |
| A library was published with another version of the BOM, which replaces yours | error                                        |
| A direct dependency is not in the BOM                                         | warning; error with `failOnUnmanaged = true` |

Start with the warning, and switch to the error once the BOM is complete.

## Exceptions

Each exception needs a reason, so that it can be reviewed:

```groovy
dependencyPolicy {
    bomExceptions = ['com.google.guava:guava': 'Fix for issue 123, until BOM 1.1']
}
```

## Limits

- The check runs in projects that use the toolkit. A project can still remove `bom` or leave the toolkit out. Review
  changes
  to `settings.gradle`, and require the build in Jenkins before merging.
- It covers the compile and runtime classpaths, not test dependencies or Gradle plugins.
- `enforcedPlatform` is not used: it changes versions without a message, and Gradle refuses to publish libraries with
  it.
