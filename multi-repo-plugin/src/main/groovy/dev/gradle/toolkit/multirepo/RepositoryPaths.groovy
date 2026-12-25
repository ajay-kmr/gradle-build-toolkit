package dev.gradle.toolkit.multirepo

class RepositoryPaths {
    /** Resolves relative paths against the base directory and keeps absolute ones. */
    static File resolve(File baseDirectory, String path) {
        File directory = new File(path)
        (directory.isAbsolute() ? directory : new File(baseDirectory, path)).canonicalFile
    }
}
