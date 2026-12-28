# local-services

Starts, stops and shows the services of a project on a developer's machine: a backend, a frontend, a worker.

- **Plugin ID:** `dev.gradle.toolkit.local-services` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Custom utility plugin
- **Builds on:** process-utils
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** see [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.local-services'
}

localServices {
    startMessage = 'Open http://localhost:5173'
    service('backend') {
        description = 'the backend'
        command = ['java', '-jar', 'build/libs/app.jar', '--server.port=8080']
        directory = file('../my-backend')
        port = 8080
        requiredFiles = ['build/libs/app.jar': 'run ./gradlew build']
    }
    service('frontend') {
        description = 'the dashboard'
        command = ['node', 'node_modules/vite/bin/vite.js', '--port', '5173', '--strictPort']
        directory = file('../my-frontend')
        environment = [BACKEND_URL: 'http://localhost:8080']
        port = 5173
        optional = true
    }
}
```

```bash
./gradlew startLocal     # stays in the foreground; Ctrl+C stops everything
./gradlew statusLocal    # in another terminal
./gradlew stopBackend    # the frontend goes on
./gradlew stopLocal
```

```text
SERVICE   STATUS   PID    PORT  STARTED              UPTIME  MEMORY  ADDRESS                NOTE
backend   RUNNING  41254  8080  2026-12-28 09:15:02  3h 5m   492 MB  http://localhost:8080
frontend  STOPPED  -      5173  -                    -       -       -
```

## Configuration

`localServices`:

| Property              | Type      | Default                  | Meaning                                                                  |
|-----------------------|-----------|--------------------------|--------------------------------------------------------------------------|
| `startMessage`        | String    | none                     | What `startLocal` says at the start, such as the address to open         |
| `restartAfterSeconds` | Long      | `60`                     | `startLocal` starts a service again that ends after it ran for this long |
| `stopTimeoutSeconds`  | Long      | `60`                     | How long a service may take to stop before it is killed                  |
| `runDirectory`        | Directory | `.gradle/local-services` | Where the running services are noted                                     |
| `mainClass`           | String    | none                     | A program of the project instead of these settings, see below            |
| `classpath`           | Files     | empty                    | The classpath of `mainClass`                                             |

`service('<name>')`, in the order in which they start:

| Property        | Type                    | Default              | Meaning                                                                                                             |
|-----------------|-------------------------|----------------------|---------------------------------------------------------------------------------------------------------------------|
| `description`   | String                  | `the service <name>` | What it is, for the task list                                                                                       |
| `command`       | List of String          | required             | The executable and its literal arguments; no shell interprets them                                                  |
| `directory`     | Directory               | project directory    | Where it runs                                                                                                       |
| `environment`   | Map of String to String | empty                | Variables added to the environment                                                                                  |
| `port`          | Integer                 | none                 | The port on which it listens. It must be free before the start                                                      |
| `optional`      | Boolean                 | `false`              | The others start without it if a required file is missing, and go on if it fails at the start                       |
| `shared`        | Boolean                 | `false`              | `startLocal` uses one that already answers on the port, such as that of a container, and `stopLocal` leaves it alone |
| `requiredFiles` | Map of String to String | empty                | Files that must exist, relative to `directory`, each with what to do if it is missing                               |

## Tasks

| Task                           | What it does                                                                            |
|--------------------------------|-----------------------------------------------------------------------------------------|
| `startLocal`                   | Starts all services and shows their output. Starts one again that ends after a while    |
| `start<Name>`                  | Starts only this one: `startBackend`; `my-app` makes `startMyApp`                       |
| `stopLocal`, `stop<Name>`      | Stops what the start tasks started, from another terminal, and waits for the end        |
| `statusLocal`                  | Shows each service with process id, port, start, uptime, memory and address             |
| `ForegroundJavaTask` (type)    | Runs a Java program that stays in the foreground and can stop in its own time at Ctrl+C |

`stopBackend` also stops the backend of `startLocal`. It is not started again, and the rest goes on.

## Ports or settings that are known only at the start

If a service needs more than fixed values, write a small program with `LocalServices` of `process-utils`. It then
describes the services, and the build script only names them for the tasks:

```groovy
dependencies {
    implementation 'dev.gradle.toolkit:process-utils:<version>'
}

localServices {
    mainClass = 'com.example.LocalStart'
    classpath.from(sourceSets.main.runtimeClasspath)
    service('backend') { description = 'the backend' }
}
```

```java
public static void main(String[] arguments) throws Exception {
    LocalService backend = new LocalService("backend", () -> new ServiceSpec("backend", command(), directory, environment(), true))
            .port(portFromSettings());
    new LocalServices(List.of(backend), Path.of(".local/run").toAbsolutePath(), System.out::println).launch("start-local", arguments);
}
```

The names must be the same in both. The other settings of `localServices` and of its services are not used then. With
the `application` plugin the same program also runs without Gradle.

## Limits and prerequisites

- The stop tasks stop only what was started with the start tasks and the same `runDirectory`. A program that was started
  in another way is shown in the status, but not stopped: the task fails and names its port.
- Without a `port`, the status cannot show the process, and does not see one that was started in another way.
- On Windows, Ctrl+C in Gradle and the stop tasks end the services at once, before they can save their state. A program of
  the project that runs without Gradle lets them finish at Ctrl+C.
- The process id is found on Linux through `/proc`, on macOS with `lsof` and on Windows with `netstat`. That of another
  user, such as in a container, is not shown. Memory is shown only on Linux. macOS and Windows are not tested yet.
- Values in `environment` are stored in the configuration cache if they are set while configuring; pass secrets from
  `providers.environmentVariable`. They never appear in arguments or messages.
