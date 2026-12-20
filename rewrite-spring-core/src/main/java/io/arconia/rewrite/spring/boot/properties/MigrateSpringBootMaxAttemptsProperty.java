package io.arconia.rewrite.spring.boot.properties;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonCreator;

import org.jspecify.annotations.Nullable;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Option;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.internal.NameCaseConvention;
import org.openrewrite.marker.Markers;
import org.openrewrite.properties.PropertiesVisitor;
import org.openrewrite.properties.tree.Properties;
import org.openrewrite.yaml.YamlIsoVisitor;
import org.openrewrite.yaml.search.FindProperty;
import org.openrewrite.yaml.tree.Yaml;

/**
 * Migrates a property for the maximum number of attempts to one for the maximum number of retries.
 * <p>
 * Spring Retry counts the first call as an attempt, while the retry support in Spring Framework only counts the
 * calls after it. The value is therefore reduced by one. A value that is not a number, such as a placeholder, is kept
 * and marked with a comment.
 */
public class MigrateSpringBootMaxAttemptsProperty extends Recipe {

    @Option(displayName = "Old property key",
            description = "The key of the property for the maximum number of attempts.",
            example = "spring.rabbitmq.template.retry.max-attempts")
    private final String oldPropertyKey;

    @Option(displayName = "New property key",
            description = "The key of the property for the maximum number of retries.",
            example = "spring.rabbitmq.template.retry.max-retries")
    private final String newPropertyKey;

    @Option(displayName = "Use relaxed binding",
            description = "Whether to match the old property key using Spring Boot relaxed binding rules. Defaults to `true`.",
            required = false)
    @Nullable
    private final Boolean relaxedBinding;

    @Option(displayName = "Configuration files path matchers",
            description = """
                    Glob expressions to match Spring Boot configuration files to modify.
                    Defaults to standard `application.yml`, `application.yaml`, and `application.properties` files (including profile-specific variants).
                    Multiple patterns are OR-ed together.
                    """,
            required = false)
    @Nullable
    private final List<String> pathExpressions;

    @JsonCreator
    public MigrateSpringBootMaxAttemptsProperty(String oldPropertyKey, String newPropertyKey, @Nullable Boolean relaxedBinding, @Nullable List<String> pathExpressions) {
        this.oldPropertyKey = oldPropertyKey;
        this.newPropertyKey = newPropertyKey;
        this.relaxedBinding = relaxedBinding;
        this.pathExpressions = pathExpressions;
    }

    @Override
    public String getDisplayName() {
        return "Migrate a property from maximum attempts to maximum retries";
    }

    @Override
    public String getDescription() {
        return "Rename a property for the maximum number of attempts to one for the maximum number of retries, and reduce its value by one because the first call is not a retry. Values that are not numbers are marked with a comment.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(new FindSpringBootConfigFiles(pathExpressions).getVisitor(), new TreeVisitor<Tree, ExecutionContext>() {
            @Override
            public @Nullable Tree visit(@Nullable Tree tree, ExecutionContext ctx) {
                Tree updated = switch (tree) {
                    case Yaml.Documents documents -> new YamlValueVisitor().visitNonNull(documents, ctx);
                    case Properties.File file -> new PropertiesValueVisitor().visitNonNull(file, ctx);
                    case null, default -> tree;
                };
                if (updated == tree) {
                    return tree;
                }
                return new RenameSpringBootPropertyKey(oldPropertyKey, newPropertyKey, relaxedBinding, pathExpressions, null).getVisitor()
                        .visit(updated, ctx);
            }
        });
    }

    private static @Nullable String toMaxRetries(String maxAttempts) {
        return maxAttempts.matches("\\d{1,9}") ? String.valueOf(Math.max(0, Integer.parseInt(maxAttempts) - 1)) : null;
    }

    private boolean matches(String key) {
        return Boolean.FALSE.equals(relaxedBinding) ? key.equals(oldPropertyKey) : NameCaseConvention.equalsRelaxedBinding(key, oldPropertyKey);
    }

    private String comment() {
        String newName = newPropertyKey.substring(newPropertyKey.lastIndexOf('.') + 1);
        return " Review this value: '%s' doesn't count the first call, so it must be one less than '%s'."
                .formatted(newName, oldPropertyKey);
    }

    private class YamlValueVisitor extends YamlIsoVisitor<ExecutionContext> {

        @Override
        public Yaml.Mapping.Entry visitMappingEntry(Yaml.Mapping.Entry entry, ExecutionContext ctx) {
            Yaml.Mapping.Entry e = super.visitMappingEntry(entry, ctx);
            if (!(e.getValue() instanceof Yaml.Scalar scalar) || !FindProperty.matches(getCursor(), oldPropertyKey, relaxedBinding)) {
                return e;
            }
            String maxRetries = toMaxRetries(scalar.getValue());
            if (maxRetries != null) {
                return e.withValue(scalar.withValue(maxRetries));
            }
            String prefix = e.getPrefix();
            return e.withPrefix(prefix + "#" + comment() + (prefix.contains("\n") ? prefix.substring(prefix.lastIndexOf('\n')) : "\n"));
        }

    }

    private class PropertiesValueVisitor extends PropertiesVisitor<ExecutionContext> {

        @Override
        public Properties visitFile(Properties.File file, ExecutionContext ctx) {
            List<Properties.Content> contents = new ArrayList<>();
            boolean changed = false;
            for (Properties.Content content : file.getContent()) {
                if (!(content instanceof Properties.Entry entry)
                        || !matches(entry.getKey())) {
                    contents.add(content);
                    continue;
                }
                changed = true;
                String maxRetries = toMaxRetries(entry.getValue().getText());
                if (maxRetries != null) {
                    contents.add(entry.withValue(entry.getValue().withText(maxRetries)));
                }
                else {
                    contents.add(new Properties.Comment(Tree.randomId(), entry.getPrefix(), Markers.EMPTY,
                            Properties.Comment.Delimiter.HASH_TAG, comment()));
                    contents.add(entry.withPrefix("\n"));
                }
            }
            return changed ? file.withContent(contents) : file;
        }

    }

    @Override
    public boolean equals(@Nullable Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        MigrateSpringBootMaxAttemptsProperty that = (MigrateSpringBootMaxAttemptsProperty) o;
        return Objects.equals(oldPropertyKey, that.oldPropertyKey) && Objects.equals(newPropertyKey, that.newPropertyKey) && Objects.equals(relaxedBinding, that.relaxedBinding) && Objects.equals(pathExpressions, that.pathExpressions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), oldPropertyKey, newPropertyKey, relaxedBinding, pathExpressions);
    }

    @Override
    public String toString() {
        return "MigrateSpringBootMaxAttemptsProperty{" +
                "oldPropertyKey='" + oldPropertyKey + '\'' +
                ", newPropertyKey='" + newPropertyKey + '\'' +
                ", relaxedBinding=" + relaxedBinding +
                ", pathExpressions=" + pathExpressions +
                '}';
    }

}
