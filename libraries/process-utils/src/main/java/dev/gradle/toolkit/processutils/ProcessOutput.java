package dev.gradle.toolkit.processutils;

/**
 * The result of a process that ended with an allowed exit code.
 *
 * @param exitCode the exit code
 * @param output   standard output
 * @param error    standard error
 */
public record ProcessOutput(int exitCode, String output, String error) {
}
