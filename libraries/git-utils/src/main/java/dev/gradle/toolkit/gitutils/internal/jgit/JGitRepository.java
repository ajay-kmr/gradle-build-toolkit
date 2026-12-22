package dev.gradle.toolkit.gitutils.internal.jgit;

import dev.gradle.toolkit.gitutils.GitCommit;
import dev.gradle.toolkit.gitutils.GitException;
import dev.gradle.toolkit.gitutils.GitMetadata;
import dev.gradle.toolkit.gitutils.GitRepository;
import dev.gradle.toolkit.gitutils.GitTag;
import dev.gradle.toolkit.gitutils.TagDistance;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevObject;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.transport.URIish;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

final class JGitRepository implements GitRepository {
    private final Repository repository;

    JGitRepository(Repository repository) {
        this.repository = repository;
    }

    private interface Operation<T> {
        T run() throws IOException, GitAPIException;
    }

    private <T> T read(String what, Operation<T> operation) throws GitException {
        try {
            return operation.run();
        } catch (GitException e) {
            throw e;
        } catch (IOException | GitAPIException | RuntimeException e) {
            throw new GitException("Cannot " + what + " in " + repository.getDirectory() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public GitMetadata getMetadata() throws GitException {
        Optional<GitCommit> commit = getLatestCommit();
        List<String> headTags = commit.isEmpty() ? List.of() : getTags().stream()
                .filter(tag -> tag.commitId().equals(commit.get().id())).map(GitTag::name).toList();
        boolean shallow = read("read history", () -> !repository.getObjectDatabase().getShallowCommits().isEmpty());
        return new GitMetadata(getCurrentBranch(), commit, headTags, hasUncommittedChanges(), shallow);
    }

    @Override
    public Optional<String> getCurrentBranch() throws GitException {
        return read("read the branch", () -> {
            Ref head = repository.exactRef(Constants.HEAD);
            return head != null && head.isSymbolic()
                    ? Optional.of(Repository.shortenRefName(head.getTarget().getName())) : Optional.empty();
        });
    }

    @Override
    public Optional<GitCommit> getLatestCommit() throws GitException {
        return getCommits(1).stream().findFirst();
    }

    @Override
    public List<GitCommit> getCommits(int limit) throws GitException {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative: " + limit);
        }
        return read("read commits", () -> {
            ObjectId head = repository.resolve(Constants.HEAD);
            return head == null ? List.of() : walk(head, null, limit);
        });
    }

    @Override
    public List<GitCommit> getCommitsBetween(Optional<String> from, String to) throws GitException {
        return read("read commits", () -> walk(resolve(to), from.isEmpty() ? null : resolve(from.get()), Integer.MAX_VALUE));
    }

    private ObjectId resolve(String revision) throws IOException {
        ObjectId id = repository.resolve(revision + "^{commit}");
        if (id == null) {
            throw new GitException("Unknown revision '" + revision + "' in " + repository.getDirectory(), null);
        }
        return id;
    }

    private List<GitCommit> walk(ObjectId from, ObjectId exclude, int limit) throws IOException {
        List<GitCommit> result = new ArrayList<>();
        try (RevWalk walk = new RevWalk(repository)) {
            walk.markStart(walk.parseCommit(from));
            if (exclude != null) {
                walk.markUninteresting(walk.parseCommit(exclude));
            }
            while (result.size() < limit) {
                RevCommit commit = walk.next();
                if (commit == null) {
                    break;
                }
                result.add(new GitCommit(commit.getName(), commit.getFullMessage(), commit.getAuthorIdent().getName(),
                        commit.getCommitterIdent().getWhenAsInstant()));
            }
        }
        return result;
    }

    @Override
    public List<GitTag> getTags() throws GitException {
        return read("read tags", () -> {
            List<GitTag> result = new ArrayList<>();
            try (RevWalk walk = new RevWalk(repository)) {
                for (Ref ref : repository.getRefDatabase().getRefsByPrefix(Constants.R_TAGS)) {
                    RevObject target = walk.peel(walk.parseAny(ref.getObjectId()));
                    if (target instanceof RevCommit) {
                        result.add(new GitTag(ref.getName().substring(Constants.R_TAGS.length()), target.getName()));
                    }
                }
            }
            result.sort(Comparator.comparing(GitTag::name));
            return result;
        });
    }

    @Override
    public Optional<TagDistance> getNearestTag(String prefix) throws GitException {
        List<GitTag> tags = getTags().stream().filter(tag -> tag.name().startsWith(prefix)).toList();
        Optional<GitCommit> head = getLatestCommit();
        if (tags.isEmpty() || head.isEmpty()) {
            return Optional.empty();
        }
        return read("find the nearest tag", () -> {
            Optional<String> nearest = nearestTagged(ObjectId.fromString(head.get().id()), tags);
            if (nearest.isEmpty()) {
                return Optional.empty();
            }
            // Several tags on one commit: prefer a release to its candidates, then the highest name.
            String name = tags.stream().filter(tag -> tag.commitId().equals(nearest.get())).map(GitTag::name)
                    .max(Comparator.comparing((String tag) -> !tag.substring(prefix.length()).contains("-"))
                            .thenComparing(Comparator.naturalOrder())).orElseThrow();
            int distance = walk(ObjectId.fromString(head.get().id()), ObjectId.fromString(nearest.get()),
                    Integer.MAX_VALUE).size();
            return Optional.of(new TagDistance(name, distance));
        });
    }

    private Optional<String> nearestTagged(ObjectId head, List<GitTag> tags) throws IOException {
        Set<String> tagged = new HashSet<>();
        tags.forEach(tag -> tagged.add(tag.commitId()));
        try (RevWalk walk = new RevWalk(repository)) {
            Deque<RevCommit> queue = new ArrayDeque<>(List.of(walk.parseCommit(head)));
            Set<String> seen = new HashSet<>(Set.of(head.getName()));
            while (!queue.isEmpty()) {
                RevCommit commit = queue.remove();
                if (tagged.contains(commit.getName())) {
                    return Optional.of(commit.getName());
                }
                for (RevCommit parent : commit.getParents()) {
                    if (seen.add(parent.getName())) {
                        queue.add(walk.parseCommit(parent));
                    }
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean hasUncommittedChanges() throws GitException {
        return read("read the status", () -> {
            try (Git git = new Git(repository)) {
                return !repository.isBare() && !git.status().call().isClean();
            }
        });
    }

    @Override
    @SuppressWarnings("PMD.PreserveStackTrace") // The cause quotes the URL, which can contain a token.
    public Optional<String> getRemoteUrl(String remote) throws GitException {
        String url = repository.getConfig().getString("remote", remote, "url");
        if (url == null) {
            return Optional.empty();
        }
        try {
            URIish uri = new URIish(url);
            // A user name is only an SSH login; in other URLs it can be a token.
            boolean ssh = uri.getScheme() == null || uri.getScheme().contains("ssh");
            return Optional.of((ssh ? uri.setPass(null) : uri.setUser(null).setPass(null)).toString());
        } catch (URISyntaxException e) {
            throw new GitException("The URL of remote '" + remote + "' is malformed.", null);
        }
    }

    @Override
    public Path getHooksDirectory() throws GitException {
        String configured = repository.getConfig().getString("core", null, "hooksPath");
        if (configured == null) {
            return repository.getCommonDirectory().toPath().resolve("hooks");
        }
        if (configured.startsWith("~/")) {
            return repository.getFS().userHome().toPath().resolve(configured.substring(2));
        }
        Path base = repository.isBare() ? repository.getDirectory().toPath() : repository.getWorkTree().toPath();
        return base.resolve(configured).normalize();
    }

    @Override
    public void createTag(String name, String message) throws GitException {
        read("create tag '" + name + "'", () -> {
            try (Git git = new Git(repository)) {
                return git.tag().setName(name).setMessage(message).setAnnotated(true).call();
            }
        });
    }

    @Override
    public void close() {
        repository.close();
    }
}
