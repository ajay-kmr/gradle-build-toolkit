# build-cache

Configures the local and remote build cache. Apply it in the settings script.

- **Plugin ID:** `dev.gradle.toolkit.build-cache` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** Gradle Build Cache; settings-level scope
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
// settings.gradle
plugins {
    id 'dev.gradle.toolkit.build-cache' version '0.1.0-SNAPSHOT'
}

toolkitBuildCache {
    remoteUrl = 'https://gradle-cache.example.com/cache/'
    pushFromCi = true
}
```

## Configuration

In the `toolkitBuildCache` block of `settings.gradle`:

| Property         | Type      | Default                         | Meaning                                                         |
|------------------|-----------|---------------------------------|-----------------------------------------------------------------|
| `localEnabled`   | Boolean   | `true`                          | Whether to use the local cache                                  |
| `localDirectory` | Directory | Gradle's default                | Where the local cache is                                        |
| `remoteUrl`      | String    | `buildCacheUrl` property        | URL of an HTTP build cache; without it there is no remote cache |
| `pushFromCi`     | Boolean   | `false`                         | Whether CI builds store results remotely; other builds never do |
| `username`       | String    | `BUILD_CACHE_USERNAME` variable | User name for the remote cache                                  |
| `password`       | String    | `BUILD_CACHE_PASSWORD` variable | Password for the remote cache                                   |

## Limits and prerequisites

- This is a settings plugin. Apply it in `settings.gradle`, not `build.gradle`.
- The build cache itself is switched on with `org.gradle.caching=true` or `--build-cache`.
- Without both user name and password, the remote cache is used anonymously.
