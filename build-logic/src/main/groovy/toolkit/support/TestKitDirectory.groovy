package toolkit.support

import org.gradle.api.tasks.Internal
import org.gradle.process.CommandLineArgumentProvider

/** Passes the shared TestKit directory to tests. The path is machine-specific, so it is not a task input. */
class TestKitDirectory implements CommandLineArgumentProvider {
    @Internal
    final String path

    TestKitDirectory(String path) {
        this.path = path
    }

    @Override
    Iterable<String> asArguments() {
        ["-Dtoolkit.testkit.dir=${path}".toString()]
    }
}
