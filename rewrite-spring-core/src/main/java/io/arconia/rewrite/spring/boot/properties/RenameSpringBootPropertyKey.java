package io.arconia.rewrite.spring.boot.properties;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import com.fasterxml.jackson.annotation.JsonCreator;

import org.jspecify.annotations.Nullable;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Option;
import org.openrewrite.Recipe;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.internal.NameCaseConvention;
import org.openrewrite.java.tree.J;
import org.openrewrite.properties.tree.Properties;
import org.openrewrite.yaml.tree.Yaml;

import io.arconia.rewrite.spring.boot.properties.trait.DynamicPropertyRegistration;
import io.arconia.rewrite.spring.boot.properties.trait.InlinedTestProperties;
import io.arconia.rewrite.spring.boot.properties.trait.PropertyCondition;
import io.arconia.rewrite.spring.boot.properties.trait.PropertyPlaceholders;

/**
 * Renames a property key in Spring Boot configuration files, including YAML and properties files, and in the places
 * in Java code that refer to it: the properties set inline by test annotations such as {@code @SpringBootTest},
 * the placeholders in annotations such as {@code @Value}, the properties registered through a
 * {@code DynamicPropertyRegistry}, and the conditions of {@code @ConditionalOnProperty}.
 * <p>
 * This recipe is a convenient wrapper around the existing {@link org.openrewrite.yaml.ChangePropertyKey} and
 * {@link org.openrewrite.properties.ChangePropertyKey} recipes, allowing you to rename the key of a property
 * in Spring Boot configuration files at once, without needing to specify the file format.
 * <p>
 * If the new key is already in use, its value is kept and the old property is removed. When the two values differ,
 * the dropped one is reported in a comment.
 * <p>
 * It relies on the {@link FindSpringBootConfigFiles} recipe to find the relevant configuration files based on
 * the provided path matchers. When path matchers are provided, Java code is left as it is.
 */
public class RenameSpringBootPropertyKey extends Recipe {

    @Option(displayName = "Old property key",
            description = "The property key to rename.",
            example = "arconia.config.profiles.test")
    private final String oldPropertyKey;

    @Option(displayName = "New property key",
            description = "The new name for the property key.",
            example = "arconia.test.profiles")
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

    @Option(displayName = "Include sub-properties",
            description = """
                    Whether to also rename the properties nested under the property key, such as `<key>.name` and `<key>[0]`, \
                    to move a whole group of properties to a new prefix. Defaults to `false`, so that only the property key \
                    itself is renamed. The nested properties are matched exactly, without relaxed binding.
                    """,
            required = false)
    @Nullable
    private final Boolean includeSubProperties;

    @JsonCreator
    public RenameSpringBootPropertyKey(String oldPropertyKey, String newPropertyKey, @Nullable Boolean relaxedBinding,
            @Nullable List<String> pathExpressions, @Nullable Boolean includeSubProperties) {
        this.oldPropertyKey = oldPropertyKey;
        this.newPropertyKey = newPropertyKey;
        this.relaxedBinding = relaxedBinding;
        this.pathExpressions = pathExpressions;
        this.includeSubProperties = includeSubProperties;
    }

    @Override
    public String getDisplayName() {
        return "Rename Spring Boot configuration property key";
    }

    @Override
    public String getDescription() {
        return "Rename the key of a property in Spring Boot configuration files and in the Java code that refers to it, " +
                "such as test annotations, `@Value` placeholders, dynamic test properties, and `@ConditionalOnProperty` conditions. " +
                "If the new key is already in use, its value is kept and a different value of the old property is reported in a comment.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        PropertyKeyMatcher keyMatcher = new PropertyKeyMatcher(oldPropertyKey, !Boolean.FALSE.equals(relaxedBinding),
                Boolean.TRUE.equals(includeSubProperties));
        return JavaPropertyReferences.visitor(pathExpressions,
                new RenameSpringBootPropertyKeyVisitor(oldPropertyKey, newPropertyKey, relaxedBinding,
                        Boolean.TRUE.equals(includeSubProperties)),
                keyMatcher, () -> new RenameJavaPropertyReferencesVisitor(keyMatcher, newPropertyKey));
    }

    private static class RenameJavaPropertyReferencesVisitor extends JavaPropertyReferences.Visitor {

        private final PropertyKeyMatcher keyMatcher;
        private final String newPropertyKey;

        RenameJavaPropertyReferencesVisitor(PropertyKeyMatcher keyMatcher, String newPropertyKey) {
            this.keyMatcher = keyMatcher;
            this.newPropertyKey = newPropertyKey;
        }

        @Override
        protected J.Annotation visitTestProperties(InlinedTestProperties properties, ExecutionContext ctx) {
            J.Annotation annotation = resolveCollision(properties);
            return testProperties(annotation)
                    .map(resolved -> resolved.map(property ->
                            new InlinedTestProperties.Property(keyMatcher.rename(property.key(), newPropertyKey), property.value())))
                    .orElse(annotation);
        }

        /**
         * When the annotation already sets the new key, its value is kept and the old property is removed, like in
         * the configuration files. A different value of the old property is reported in a comment.
         */
        private J.Annotation resolveCollision(InlinedTestProperties properties) {
            // The same property in a different format is not a collision.
            if (keyMatcher.matchesKey(newPropertyKey)) {
                return properties.getTree();
            }
            List<InlinedTestProperties.Property> all = properties.getProperties();
            Optional<InlinedTestProperties.Property> newProperty = all.stream().filter(property -> isNewKey(property.key())).findFirst();
            Optional<InlinedTestProperties.Property> oldProperty = all.stream().filter(property -> keyMatcher.matchesKey(property.key())).findFirst();
            if (newProperty.isEmpty() || oldProperty.isEmpty()) {
                return properties.getTree();
            }
            J.Annotation annotation = properties.map(property -> keyMatcher.matchesKey(property.key()) ? null : property);
            String oldValue = oldProperty.get().value();
            if (oldValue.equals(newProperty.get().value())) {
                return annotation;
            }
            return testProperties(annotation)
                    .map(remaining -> remaining.comment(this::isNewKey, PropertyKeyCollisions.comment(keyMatcher.key(), oldValue)))
                    .orElse(annotation);
        }

        private boolean isNewKey(String key) {
            return keyMatcher.relaxedBinding() ? NameCaseConvention.equalsRelaxedBinding(key, newPropertyKey) : key.equals(newPropertyKey);
        }

        @Override
        protected J.Annotation visitCondition(PropertyCondition condition, ExecutionContext ctx) {
            return condition.renameKeys(key -> keyMatcher.rename(key, newPropertyKey));
        }

        @Override
        protected J.Literal visitPlaceholders(PropertyPlaceholders placeholders, ExecutionContext ctx) {
            return placeholders.renameKeys(key -> keyMatcher.rename(key, newPropertyKey));
        }

        @Override
        protected J visitRegistration(DynamicPropertyRegistration registration, ExecutionContext ctx) {
            String newKey = keyMatcher.rename(registration.getKey(), newPropertyKey);
            return newKey.equals(registration.getKey()) ? registration.getTree() : registration.withKey(newKey);
        }

    }

    private static class RenameSpringBootPropertyKeyVisitor extends TreeVisitor<Tree, ExecutionContext> {

        private final String oldPropertyKey;
        private final String newPropertyKey;
        @Nullable
        private final Boolean relaxedBinding;
        private final boolean includeSubProperties;

        public RenameSpringBootPropertyKeyVisitor(String oldPropertyKey, String newPropertyKey, @Nullable Boolean relaxedBinding,
                boolean includeSubProperties) {
            this.oldPropertyKey = oldPropertyKey;
            this.newPropertyKey = newPropertyKey;
            this.relaxedBinding = relaxedBinding;
            this.includeSubProperties = includeSubProperties;
        }

        @Override
        public @Nullable Tree visit(@Nullable Tree tree, ExecutionContext ctx) {
            if (tree == null) {
                return null;
            }

            Tree resolved = new PropertyKeyCollisions(oldPropertyKey, newPropertyKey, !Boolean.FALSE.equals(relaxedBinding))
                    .resolve(tree, ctx);
            return switch (resolved) {
                case Yaml.Documents yamlTree -> getYamlVisitor().visit(yamlTree, ctx);
                case Properties.File propertiesTree -> getPropertiesVisitor().visit(propertiesTree, ctx);
                default -> resolved;
            };
        }

        private TreeVisitor<?, ExecutionContext> getYamlVisitor() {
            Recipe yamlRecipe = new org.openrewrite.yaml.ChangePropertyKey(
                    oldPropertyKey, newPropertyKey, !Boolean.FALSE.equals(relaxedBinding), List.of(), null);
            return yamlRecipe.getVisitor();
        }

        private TreeVisitor<?, ExecutionContext> getPropertiesVisitor() {
            Recipe propertiesRecipe = new org.openrewrite.properties.ChangePropertyKey(
                    oldPropertyKey, newPropertyKey, !Boolean.FALSE.equals(relaxedBinding), false);
            if (!includeSubProperties) {
                return propertiesRecipe.getVisitor();
            }
            // The key itself keeps relaxed binding, the nested properties are matched exactly.
            Recipe subPropertiesRecipe = new org.openrewrite.properties.ChangePropertyKey(
                    Pattern.quote(oldPropertyKey) + "([.\\[].+)", newPropertyKey + "$1", false, true);
            return new TreeVisitor<Tree, ExecutionContext>() {
                @Override
                public @Nullable Tree visit(@Nullable Tree tree, ExecutionContext ctx) {
                    return subPropertiesRecipe.getVisitor().visit(propertiesRecipe.getVisitor().visit(tree, ctx), ctx);
                }
            };
        }

    }

    @Override
    public boolean equals(@Nullable Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        RenameSpringBootPropertyKey that = (RenameSpringBootPropertyKey) o;
        return Objects.equals(oldPropertyKey, that.oldPropertyKey) && Objects.equals(newPropertyKey, that.newPropertyKey) && Objects.equals(relaxedBinding, that.relaxedBinding) && Objects.equals(pathExpressions, that.pathExpressions) && Objects.equals(includeSubProperties, that.includeSubProperties);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), oldPropertyKey, newPropertyKey, relaxedBinding, pathExpressions, includeSubProperties);
    }

    @Override
    public String toString() {
        return "RenameSpringBootPropertyKey{" +
                "oldPropertyKey='" + oldPropertyKey + '\'' +
                ", newPropertyKey='" + newPropertyKey + '\'' +
                ", relaxedBinding=" + relaxedBinding +
                ", pathExpressions=" + pathExpressions +
                ", includeSubProperties=" + includeSubProperties +
                '}';
    }

}
