package dev.gradle.toolkit.multirepo

import java.nio.file.Files

/** Structured Git operations that exchange commits with a remote or rewrite the current branch. */
class MultiRepoGitSpec extends MultiRepoSpecification {
    private static final List<String> REPOSITORIES = ['core', 'api']

    def setup() {
        gitRepositories()
    }

    def "fetch gets new commits without changing the current branch"() {
        given:
        remotes('origin')
        commitToRemote('origin', 'main', 'theirs.txt')
        configure 'git { fetch() }'

        when:
        def result = build.run('multiRepoGit')

        then:
        REPOSITORIES.every { subject(it, 'origin/main') == 'Add theirs.txt' }
        REPOSITORIES.every { subject(it, 'main') == 'Initial' }
        REPOSITORIES.every { !Files.exists(build.path("$it/theirs.txt")) }
        hasSummary(result, 2, 0, 0, 0)
    }

    def "fetch removes branches that the remote no longer has only with prune: #operation"() {
        given:
        remotes('origin')
        REPOSITORIES.each {
            build.git('-C', it, 'push', '-q', 'origin', 'main:old')
                    .git('-C', "remotes/origin/$it", 'branch', '-D', 'old')
        }
        configure "git { $operation }"

        when:
        build.run('multiRepoGit')

        then:
        REPOSITORIES.every { hasRevision(it, 'refs/remotes/origin/old') == kept }

        where:
        operation                 | kept
        'fetch { prune = true }'  | false
        'fetch { prune = false }' | true
    }

    def "fetch uses the configured remote"() {
        given:
        remotes('origin', 'backup')
        ['origin', 'backup'].each { commitToRemote(it, 'main', 'theirs.txt') }
        configure "git { fetch { remote = 'backup' } }"

        when:
        build.run('multiRepoGit')

        then:
        REPOSITORIES.every { subject(it, 'backup/main') == 'Add theirs.txt' }
        REPOSITORIES.every { subject(it, 'origin/main') == 'Initial' }
    }

    def "pull updates the current branch: #operation"() {
        given: 'a different new commit in each place that could be pulled from'
        remotes('origin', 'backup')
        commitToRemote('origin', 'main', 'origin-main.txt')
        commitToRemote('origin', 'develop', 'origin-develop.txt')
        commitToRemote('backup', 'develop', 'backup-develop.txt')
        configure "git { $operation }"

        when:
        def result = build.run('multiRepoGit')

        then:
        REPOSITORIES.every { subject(it, 'main') == "Add $pulled" }
        REPOSITORIES.every { Files.exists(build.path("$it/$pulled")) }
        hasSummary(result, 2, 0, 0, 0)

        where:
        operation                                         | pulled
        'pull()'                                          | 'origin-main.txt'
        "pull { branch = 'develop' }"                     | 'origin-develop.txt'
        "pull { remote = 'backup'; branch = 'develop' }"  | 'backup-develop.txt'
    }

    def "push sends commits to the configured remote and branch: #operation"() {
        given:
        remotes('origin', 'backup')
        REPOSITORIES.each {
            commit(it, 'ours.txt')
            build.git('-C', it, 'branch', 'develop')
        }
        configure "git { $operation }"

        when:
        def result = build.run('multiRepoGit')

        then: 'only the expected branch of the expected remote has the commit'
        REPOSITORIES.every { repository ->
            ['origin', 'backup'].collectMany { remote ->
                git("remotes/$remote/$repository", 'for-each-ref', "--format=$remote/%(refname:short) %(subject)")
                        .readLines().findAll { it.endsWith(' Add ours.txt') }*.replace(' Add ours.txt', '')
            } == [pushed]
        }
        hasSummary(result, 2, 0, 0, 0)

        where:
        operation                                         | pushed
        'push()'                                          | 'origin/main'
        "push { branch = 'develop' }"                     | 'origin/develop'
        "push { remote = 'backup'; branch = 'develop' }"  | 'backup/develop'
    }

    def "push never overwrites commits that only the remote has"() {
        given:
        remotes('origin')
        commitToRemote('origin', 'main', 'theirs.txt')
        REPOSITORIES.each { commit(it, 'ours.txt') }
        configure 'git { push() }'

        when:
        def result = build.fail('multiRepoGit')

        then:
        REPOSITORIES.every { subject("remotes/origin/$it", 'main') == 'Add theirs.txt' }
        result.output.contains('[rejected]')
        hasSummary(result, 0, 2, 0, 0)
    }

    def "merge combines diverged branches without asking for a message"() {
        given:
        diverge('feature.txt', 'main.txt')
        configure "git { merge { branch = 'feature' } }"

        when:
        def result = build.run('multiRepoGit')

        then:
        REPOSITORIES.every { subject(it, 'main') == "Merge branch 'feature'" }
        REPOSITORIES.every { subject(it, 'main^1') == 'Add main.txt' && subject(it, 'main^2') == 'Add feature.txt' }
        REPOSITORIES.every { Files.exists(build.path("$it/feature.txt")) && Files.exists(build.path("$it/main.txt")) }
        hasSummary(result, 2, 0, 0, 0)
    }

    def "rebase puts the current branch on top of the other one"() {
        given:
        diverge('feature.txt', 'main.txt')
        configure "git { rebase { branch = 'feature' } }"

        when:
        def result = build.run('multiRepoGit')

        then:
        REPOSITORIES.every {
            git(it, 'log', '--format=%s', 'main').readLines() == ['Add main.txt', 'Add feature.txt', 'Initial']
        }
        REPOSITORIES.every { git(it, 'branch', '--show-current') == 'main' }
        hasSummary(result, 2, 0, 0, 0)
    }

    def "a conflict fails #operation, skips the rest of the repository and is left for the user"() {
        given: 'a conflict in core only'
        diverge('feature.txt', 'main.txt')
        build.git('-C', 'core', 'checkout', '-q', 'feature')
        commit('core', 'tracked.txt', 'from feature')
        build.git('-C', 'core', 'checkout', '-q', 'main')
        commit('core', 'tracked.txt', 'from main')
        configure "git { $operation { branch = 'feature' }; createBranch { branch = 'after' } }"

        when:
        def result = build.fail('multiRepoGit')

        then:
        result.output.contains('FAILED core')
        result.output.contains('CONFLICT')
        build.read('core/tracked.txt').contains('<<<<<<<')
        hasRevision('core', inProgress)
        !hasRevision('core', 'refs/heads/after')

        and: 'the other repository is not affected'
        hasRevision('api', 'refs/heads/after')
        Files.exists(build.path('api/feature.txt'))
        hasSummary(result, 2, 1, 1, 0)

        where:
        operation | inProgress
        'merge'   | 'MERGE_HEAD'
        'rebase'  | 'REBASE_HEAD'
    }

    def "#operation requires a branch"() {
        given:
        configure "git { $operation() }"

        when:
        def result = build.fail('multiRepoGit')

        then:
        result.output.contains("FAILED core: Git operation '$operation' requires 'branch'")
        hasSummary(result, 0, 2, 0, 0)

        where:
        operation << ['merge', 'rebase']
    }

    def "reset changes only what its mode covers: #operation"() {
        given: 'a second commit, and a staged change on top of it'
        REPOSITORIES.each {
            commit(it, 'tracked.txt', 'second')
            build.file("$it/tracked.txt", 'staged')
            build.git('-C', it, 'add', 'tracked.txt')
        }
        configure "git { $operation }"

        when:
        def result = build.run('multiRepoGit')

        then:
        REPOSITORIES.every { subject(it, 'HEAD') == head }
        REPOSITORIES.every { git(it, 'show', ':tracked.txt') == index }
        REPOSITORIES.every { build.read("$it/tracked.txt") == file }
        hasSummary(result, 2, 0, 0, 0)

        where:
        operation                                      | head              | index      | file
        'reset()'                                      | 'Add tracked.txt' | 'second'   | 'staged'
        "reset { target = 'HEAD~1' }"                  | 'Initial'         | 'original' | 'staged'
        "reset { mode = '--soft'; target = 'HEAD~1' }" | 'Initial'         | 'staged'   | 'staged'
        "reset { mode = '--hard' }"                    | 'Add tracked.txt' | 'second'   | 'second'
        "reset { mode = '--hard'; target = 'HEAD~1' }" | 'Initial'         | 'original' | 'original'
    }

    def "reset never treats the target as a path"() {
        given:
        REPOSITORIES.each {
            build.file("$it/tracked.txt", 'staged')
            build.git('-C', it, 'add', 'tracked.txt')
        }
        configure "git { reset { target = 'tracked.txt' } }"

        when:
        def result = build.fail('multiRepoGit')

        then:
        REPOSITORIES.every { git(it, 'show', ':tracked.txt') == 'staged' }
        hasSummary(result, 0, 2, 0, 0)
    }

    /** Adds bare remotes with branch main to both repositories. The first one is the upstream of main. */
    private void remotes(String... names) {
        REPOSITORIES.each { repository ->
            names.eachWithIndex { name, index ->
                String remote = "remotes/$name/$repository"
                build.git('init', '-q', '--bare', '-b', 'main', remote)
                        .git('-C', repository, 'remote', 'add', name, build.path(remote).toString())
                        .git('-C', repository, 'push', '-q', *(index == 0 ? ['-u'] : []), name, 'main')
            }
        }
    }

    /** Adds a commit to a branch of the remote, as another user would. Creates the branch from main if needed. */
    private void commitToRemote(String remote, String branch, String file) {
        REPOSITORIES.each {
            String clone = "clones/$remote/$branch/$it"
            build.git('clone', '-q', build.path("remotes/$remote/$it").toString(), clone)
                    .git('-C', clone, 'checkout', '-q', '-B', branch)
            commit(clone, file)
            build.git('-C', clone, 'push', '-q', 'origin', branch)
        }
    }

    /** Adds one commit to a new branch feature and another one to main, which stays the current branch. */
    private void diverge(String featureFile, String mainFile) {
        REPOSITORIES.each {
            build.git('-C', it, 'checkout', '-q', '-b', 'feature')
            commit(it, featureFile)
            build.git('-C', it, 'checkout', '-q', 'main')
            commit(it, mainFile)
        }
    }

    private void commit(String repository, String file, String content = file) {
        build.file("$repository/$file", content)
                .git('-C', repository, 'add', file)
                .git('-C', repository, 'commit', '-q', '-m', "Add $file")
    }

    private String subject(String repository, String revision) {
        git(repository, 'log', '-1', '--format=%s', revision)
    }

    private boolean hasRevision(String repository, String revision) {
        start(repository, 'rev-parse', '--quiet', '--verify', revision).waitFor() == 0
    }

    /** The output of a Git command that only reads. */
    private String git(String repository, String... arguments) {
        Process process = start(repository, arguments)
        String output = process.inputStream.text.trim()
        assert process.waitFor() == 0: output
        output
    }

    private Process start(String repository, String... arguments) {
        def builder = new ProcessBuilder(['git', '-C', build.path(repository).toString(), *arguments])
                .redirectErrorStream(true)
        builder.environment().putAll([GIT_CONFIG_GLOBAL: '/dev/null', GIT_CONFIG_SYSTEM: '/dev/null'])
        builder.start()
    }
}
