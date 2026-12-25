package dev.gradle.toolkit.multirepo.task

import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

/** Lets only one multi-repo task run at a time, because they work in the same directories. */
abstract class RepositoryLock implements BuildService<BuildServiceParameters.None> {
}
