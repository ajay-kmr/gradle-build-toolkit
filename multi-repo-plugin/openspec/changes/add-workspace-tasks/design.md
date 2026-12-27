## Context
The script published the toolkit first because its plugins had to exist before a build could use them. A build that includes the toolkit from source has the plugin without publishing it.

## Decisions
- `repositories.conf` stays the list of repositories, because other tools read it.
- Dependencies are read from the Gradle files of the repositories, so their order needs no second list.
- Steps run in parallel inside one task. Each repository is a separate Gradle build with its own Wrapper.
- Settings: option, then environment, then settings file.

## Risks
- An unknown repository name now fails, where the script did nothing.
- On Windows a Gradle daemon cannot stop a program gently. Programs that must save their state need a start script outside Gradle.
