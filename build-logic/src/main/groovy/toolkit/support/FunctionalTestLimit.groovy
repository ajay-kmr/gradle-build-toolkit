package toolkit.support

import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

/** Limits how many modules run functional tests at once, because each starts Gradle daemons. */
abstract class FunctionalTestLimit implements BuildService<BuildServiceParameters.None> {
}
