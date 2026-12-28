# Design

## Two ways to describe services

Most projects need fixed values, which the build script holds. Application reads ports from a settings file, computes the
environment and also starts without Gradle. For that a project has its own main class with `LocalServices`; the build
script then only names the services, because tasks have to exist before the program runs.

## Stopping from another process

Ending a service from outside is not enough: `startLocal` would start it again. The start program therefore notes each of
its services in the run directory and stops them itself when a file asks for it. The note has the process id and the
start time, so a leftover of a killed program is recognized. A service that was stopped no longer belongs to the start
program, because another one may run it by then.

## A process of its own

The services run below a Java process, not in the Gradle daemon. Gradle ends a daemon 10 seconds after a build was
cancelled, and services may need longer. The services of the build script go to that process through its input, since the
environment can hold secrets and arguments are visible to all users.

## Not included

- Waiting until a service is healthy: only whether its port answers is checked.
- Starting in the background: the output and Ctrl+C belong to the terminal.
