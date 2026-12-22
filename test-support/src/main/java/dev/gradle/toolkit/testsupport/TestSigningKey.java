package dev.gradle.toolkit.testsupport;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A throwaway PGP key in its own key ring, made with the {@code gpg} command.
 */
public final class TestSigningKey implements AutoCloseable {
    private final Path home;

    private TestSigningKey(Path home) {
        this.home = home;
    }

    /**
     * Returns whether {@code gpg} is installed.
     */
    public static boolean isSupported() throws InterruptedException {
        try {
            return new ProcessBuilder("gpg", "--version").redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).start().waitFor() == 0;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Creates a key without a password in an empty directory.
     */
    public static TestSigningKey create(Path home) throws IOException, InterruptedException {
        TestSigningKey key = new TestSigningKey(home);
        if (key.gpg("--passphrase", "", "--quick-generate-key", "Test <t@example.com>", "rsa2048", "sign", "never")
                .waitFor() != 0) {
            throw new IllegalStateException("gpg could not create a key");
        }
        return key;
    }

    /**
     * Returns the private key as text.
     */
    public String armoredPrivateKey() throws IOException {
        return new String(gpg("--armor", "--export-secret-keys").getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    /**
     * Returns whether a detached signature of a file was made with this key.
     */
    public boolean verifies(Path file, Path signature) throws IOException, InterruptedException {
        return gpg("--verify", signature.toString(), file.toString()).waitFor() == 0;
    }

    private Process gpg(String... arguments) throws IOException {
        List<String> command = new ArrayList<>(List.of("gpg", "--homedir", home.toString(), "--batch"));
        command.addAll(List.of(arguments));
        return new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
    }

    /**
     * Stops the agent that gpg starts for the key ring.
     */
    @Override
    public void close() throws IOException, InterruptedException {
        new ProcessBuilder("gpgconf", "--homedir", home.toString(), "--kill", "all").start().waitFor();
    }
}
