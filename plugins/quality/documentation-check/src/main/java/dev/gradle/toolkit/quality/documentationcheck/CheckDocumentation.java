package dev.gradle.toolkit.quality.documentationcheck;

import dev.gradle.toolkit.validationutils.ValidationResult;
import dev.gradle.toolkit.validationutils.Violation;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks documents and reports every problem.
 */
@UntrackedTask(because = "The files that links point to are known only after reading the documents")
public abstract class CheckDocumentation extends DefaultTask {
    /**
     * The directory that required documents are relative to.
     */
    @Internal
    public abstract DirectoryProperty getBaseDirectory();

    /**
     * Documents that must exist.
     */
    @Input
    public abstract ListProperty<String> getRequiredDocuments();

    /**
     * Markdown files whose links are checked.
     */
    @Internal
    public abstract ConfigurableFileCollection getDocuments();

    /**
     * Checks the documents.
     */
    @TaskAction
    public void check() throws IOException {
        List<Violation> violations = new ArrayList<>();
        Path base = getBaseDirectory().get().getAsFile().toPath();
        for (String required : getRequiredDocuments().get()) {
            if (!Files.isRegularFile(base.resolve(required))) {
                violations.add(new Violation(required, "the required document does not exist.",
                        "Create it or remove it from documentationCheck.requiredDocuments."));
            }
        }
        for (File document : getDocuments()) {
            for (MarkdownLinks.Link link : MarkdownLinks.find(Files.readString(document.toPath()))) {
                if (!link.isResolvedFrom(document.toPath().getParent())) {
                    violations.add(new Violation(document + ":" + link.line(),
                            "the link target '" + link.target() + "' does not exist.", "Correct the link or add the file."));
                }
            }
        }
        if (!violations.isEmpty()) {
            throw new GradleException(new ValidationResult(violations).describe("Documentation check failed:"));
        }
    }
}
