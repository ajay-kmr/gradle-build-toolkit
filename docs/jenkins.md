# Jenkins

The `Jenkinsfile` builds and tests every branch. On `main` it also publishes the toolkit.

| Stage          | What it does                                    | When                                       |
|----------------|-------------------------------------------------|--------------------------------------------|
| Validate specs | Checks everything in `openspec/`                | always                                     |
| Build          | `./gradlew clean build`, then reports the tests | always                                     |
| Publish        | `./gradlew publish` to the toolkit's repository | on `main`, if `TOOLKIT_PUBLISH_URL` is set |

## Set it up

1. **Agent:** Linux with JDK 21, Git, `gpg` and Node.js with `npx`. Without `gpg`, the signature tests are skipped. It
   needs
   access to Maven Central, the Gradle Plugin Portal and the npm registry.
2. **Jenkins plugins:** Pipeline, Git, JUnit and Credentials Binding.
3. **Job:** create a *Multibranch Pipeline* for this repository. The publish stage needs the branch name, which a
   plain pipeline job does not provide.
4. **Publishing:** set the environment variable `TOOLKIT_PUBLISH_URL` in Jenkins, and add a *Username with password*
   credential with the ID `toolkit-repository`. Until then, the publish stage is skipped.

## Good to know

- The version comes from `toolkitVersion` in `gradle.properties`. While it ends in `-SNAPSHOT`, `main` publishes
  snapshots. To release, commit a version without that suffix, then go back to the next snapshot: most repositories
  reject publishing the same release twice.
- A clean build takes about 15 minutes on a 4-core machine. Later builds are faster, because Gradle caches results in
  the home directory of the Jenkins user.
