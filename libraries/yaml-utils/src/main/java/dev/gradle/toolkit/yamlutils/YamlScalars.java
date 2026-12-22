package dev.gradle.toolkit.yamlutils;

import org.snakeyaml.engine.v2.api.ConstructNode;
import org.snakeyaml.engine.v2.nodes.Tag;
import org.snakeyaml.engine.v2.resolver.ScalarResolver;
import org.snakeyaml.engine.v2.schema.CoreSchema;
import org.snakeyaml.engine.v2.schema.Schema;
import tools.jackson.dataformat.yaml.util.StringQuotingChecker;

import java.io.Serial;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The core schema of YAML 1.2, with numbers such as {@code 08} as text.
 */
final class YamlScalars implements Schema {
    /**
     * Jackson takes a leading zero for octal, and fails on these.
     */
    private static final Pattern INVALID_OCTAL = Pattern.compile("[-+]?0[0-9]*[89][0-9]*");

    private final Schema core = new CoreSchema();
    private final ScalarResolver resolver = core.getScalarResolver();

    @Override
    public ScalarResolver getScalarResolver() {
        return (value, implicit) -> INVALID_OCTAL.matcher(value).matches() ? Tag.STR : resolver.resolve(value, implicit);
    }

    @Override
    public Map<Tag, ConstructNode> getSchemaTagConstructors() {
        return core.getSchemaTagConstructors();
    }

    /**
     * Also quotes text that this schema would read back as another type, such as {@code 0x1F}.
     */
    static final class Quoting extends StringQuotingChecker.Default {
        @Serial
        private static final long serialVersionUID = 1L;
        private static final ScalarResolver RESOLVER = new CoreSchema().getScalarResolver();

        @Override
        public boolean needToQuoteValue(String value) {
            return super.needToQuoteValue(value) || RESOLVER.resolve(value, true) != Tag.STR;
        }
    }
}
