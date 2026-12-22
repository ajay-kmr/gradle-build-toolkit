package dev.gradle.toolkit.git.gitchangelog;

import dev.gradle.toolkit.gitutils.GitCommit;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChangelogFormatterTest {
    private static GitCommit commit(String message) {
        return new GitCommit("0123456789", message, "T", Instant.EPOCH);
    }

    @Test
    void groupsByTypeAndKeepsUnconventional() {
        assertEquals("""
                # T
                
                ## Breaking changes
                
                - drop x (01234567)
                - y (01234567)
                
                ## Features
                
                - **api:** add z (01234567)
                
                ## Other
                
                - whatever: not a type (01234567)
                - Update stuff (01234567)
                """, ChangelogFormatter.format("T", List.of(commit("feat!: drop x"), commit("whatever: not a type"),
                commit("feat(api): add z"), commit("Update stuff"), commit("fix: y\n\nBREAKING CHANGE: z"))));
    }

    @Test
    void statesWhenEmpty() {
        assertEquals("# T\n\nNo changes.\n", ChangelogFormatter.format("T", List.of()));
    }
}
