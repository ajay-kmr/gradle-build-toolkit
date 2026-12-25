package dev.gradle.toolkit.multirepo.git

class GitExecutor {
    final runner
    final String executable
    /** For each repository, whether each stash() of this run that was not popped yet saved anything. */
    private final Map<File, List<Boolean>> stashes = [:].withDefault { [] }

    GitExecutor(runner, String executable) { this.runner = runner; this.executable = executable }

    Map execute(File repository, Map operation) {
        List<String> args = ['-C', repository.absolutePath]
        switch (operation.operation) {
            case 'status': args += ['status', '--short', '--branch']; break
            case 'fetch': args += ['fetch']; if (operation.prune) args << '--prune'; if (operation.remote) args << operation.remote; break
            case 'pull':
                args += ['pull']
                if (operation.remote || operation.branch) args << (operation.remote ?: 'origin')
                if (operation.branch) args << operation.branch
                break
            case 'push':
                args += ['push']
                if (operation.remote || operation.branch) args << (operation.remote ?: 'origin')
                if (operation.branch) args << operation.branch
                break
            case 'checkout': if (!operation.branch) return missing('branch', operation); args += ['checkout', operation.branch, '--']; break
            case 'createBranch': if (!operation.branch) return missing('branch', operation); args += ['checkout', '-b', operation.branch]; break
            case 'deleteBranch': if (!operation.branch) return missing('branch', operation); args += ['branch', '-d', operation.branch]; break
            case 'merge': if (!operation.branch) return missing('branch', operation); args += ['merge', operation.branch]; break
            case 'rebase': if (!operation.branch) return missing('branch', operation); args += ['rebase', operation.branch]; break
            case 'commit':
                if (!operation.message) return missing('message', operation)
                return commit(repository, args + ['commit'] + (operation.all ? ['-a'] : []) + ['-m', operation.message])
            case 'stash': return stash(repository, args)
            case 'stashPop': return stashPop(repository, args)
            case 'reset': args += ['reset', operation.mode ?: '--mixed']; if (operation.target) args += [operation.target, '--']; break
            case 'log': args += ['log', '--oneline', "-n${operation.count ?: 10}"]; break
            case 'currentBranch': args += ['branch', '--show-current']; break
            case 'remotes': args += ['remote', '-v']; break
            default: return [status: 'FAILED', message: "Unsupported Git operation '${operation.operation}'"]
        }
        runner.git(repository, [executable] + args)
    }

    /** Git exits with 1 when there is nothing to commit, but also when a hook rejects the commit. */
    private Map commit(File repository, List<String> args) {
        Map result = runner.git(repository, [executable] + args)
        // A dry run runs no hooks, and exits with 1 only when there is nothing to commit.
        if (result.exitCode == 1 && runner.git(repository, [executable] + args + ['--dry-run'], true).exitCode == 1) {
            return [status: 'SKIPPED', message: 'there is nothing to commit']
        }
        result
    }

    /** Git succeeds without saving anything when there are no changes, so remember whether it did. */
    private Map stash(File repository, List<String> args) {
        String before = newestStash(repository, args)
        Map result = runner.git(repository, [executable] + args + ['stash'])
        stashes[repository] << (newestStash(repository, args) != before)
        result
    }

    /** Whether stash() saved changes in this run that were not restored. */
    boolean hasUnrestoredStash(File repository) { stashes[repository].any() }

    private Map stashPop(File repository, List<String> args) {
        if (stashes[repository] && !stashes[repository].removeLast()) {
            return [status: 'SKIPPED', message: 'the earlier stash operation saved nothing, so there is nothing to restore']
        }
        runner.git(repository, [executable] + args + ['stash', 'pop'])
    }

    private String newestStash(File repository, List<String> args) {
        runner.git(repository, [executable] + args + ['rev-parse', '--quiet', '--verify', 'refs/stash'], true).stdout
    }

    private static Map missing(String key, Map operation) {
        [status: 'FAILED', message: "Git operation '${operation.operation}' requires '${key}'"]
    }
}
