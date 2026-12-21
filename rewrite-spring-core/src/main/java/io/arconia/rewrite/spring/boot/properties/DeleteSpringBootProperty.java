package io.arconia.rewrite.spring.boot.properties;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonCreator;

import org.jspecify.annotations.Nullable;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Option;
import org.openrewrite.Recipe;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.java.tree.J;
import org.openrewrite.properties.search.FindProperties;
import org.openrewrite.properties.tree.Properties;
import org.openrewrite.yaml.search.FindProperty;
import org.openrewrite.yaml.tree.Yaml;

import io.arconia.rewrite.spring.boot.properties.trait.DynamicPropertyRegistration;
import io.arconia.rewrite.spring.boot.properties.trait.InlinedTestProperties;

/**
 * Deletes a property in Spring Boot configuration files, including YAML and properties files, and in the Java code
 * that sets it: the properties set inline by test annotations such as {@code @SpringBootTest}, and the properties
 * registered through a {@code DynamicPropertyRegistry} when no value is required.
 * <p>
 * This recipe is a convenient wrapper around the existing {@link org.openrewrite.yaml.DeleteProperty} and
 * {@link org.openrewrite.properties.DeleteProperty} recipes, allowing you to delete a property
 * in Spring Boot configuration files at once, without needing to specify the file format.
 * <p>
 * It relies on the {@link FindSpringBootConfigFiles} recipe to find the relevant configuration files based on
 * the provided path matchers. When path matchers are provided, Java code is left as it is.
 */
public class DeleteSpringBootProperty extends Recipe {

    @Option(displayName = "Property key",
            description = "The key of the property to delete.",
            example = "arconia.modes.name")
    private final String propertyKey;

    @Option(displayName = "Use relaxed binding",
            description = "Whether to match the property key using Spring Boot relaxed binding rules. Defaults to `true`.",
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

    @Option(displayName = "Property value",
            description = "Only delete the property when it has this value. By default, the property is deleted whatever its value.",
            required = false,
            example = "true")
    @Nullable
    private final String propertyValue;

    public DeleteSpringBootProperty(String propertyKey, @Nullable Boolean relaxedBinding, @Nullable List<String> pathExpressions) {
        this(propertyKey, relaxedBinding, pathExpressions, null);
    }

    @JsonCreator
    public DeleteSpringBootProperty(String propertyKey, @Nullable Boolean relaxedBinding, @Nullable List<String> pathExpressions,
            @Nullable String propertyValue) {
        this.propertyValue = propertyValue;
        this.propertyKey = propertyKey;
        this.relaxedBinding = relaxedBinding;
        this.pathExpressions = pathExpressions;
    }

    @Override
    public String getDisplayName() {
        return "Delete a Spring Boot configuration property";
    }

    @Override
    public String getDescription() {
        return "Delete a property in Spring Boot configuration files and in the Java code that sets it, such as test annotations " +
                "and dynamic test properties. Optionally, only when it has a given value.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        PropertyKeyMatcher keyMatcher = new PropertyKeyMatcher(propertyKey, !Boolean.FALSE.equals(relaxedBinding), false);
        return JavaPropertyReferences.visitor(pathExpressions,
                new DeleteSpringBootPropertyKeyVisitor(propertyKey, relaxedBinding, propertyValue),
                keyMatcher, () -> new JavaPropertyReferences.Visitor() {
                    @Override
                    protected J.Annotation visitTestProperties(InlinedTestProperties properties, ExecutionContext ctx) {
                        return properties.map(property -> keyMatcher.matchesKey(property.key())
                                && (propertyValue == null || propertyValue.equals(property.value())) ? null : property);
                    }

                    // The value of a dynamic property is only known when the test runs.
                    @Override
                    protected boolean removeRegistration(DynamicPropertyRegistration registration, ExecutionContext ctx) {
                        return propertyValue == null && keyMatcher.matchesKey(registration.getKey());
                    }
                });
    }

    private static class DeleteSpringBootPropertyKeyVisitor extends TreeVisitor<Tree, ExecutionContext> {

        // A temporary key that is never written to a file.
        private static final String DELETED_KEY = "__deleted_property__";

        private final String propertyKey;
        @Nullable
        private final Boolean relaxedBinding;
        @Nullable
        private final String propertyValue;

        public DeleteSpringBootPropertyKeyVisitor(String propertyKey, @Nullable Boolean relaxedBinding, @Nullable String propertyValue) {
            this.propertyValue = propertyValue;
            this.propertyKey = propertyKey;
            this.relaxedBinding = relaxedBinding;
        }

        @Override
        public @Nullable Tree visit(@Nullable Tree tree, ExecutionContext ctx) {
            if (tree == null) {
                return null;
            }

            return switch (tree) {
                case Yaml.Documents yamlTree when propertyValue != null -> yamlTree.withDocuments(
                        ListUtils.map(yamlTree.getDocuments(), document -> hasValue(document, propertyValue)
                                ? (Yaml.Document) getYamlVisitor().visitNonNull(document, ctx)
                                : document));
                case Yaml.Documents yamlTree -> getYamlVisitor().visit(yamlTree, ctx);
                case Properties.File propertiesTree when propertyValue != null -> deleteIfValue(propertiesTree, propertyValue, ctx);
                case Properties.File propertiesTree -> getPropertiesVisitor(propertyKey).visit(propertiesTree, ctx);
                default -> tree;
            };
        }

        private boolean hasValue(Yaml.Document document, String value) {
            return FindProperty.find(document, propertyKey, relaxedBinding).stream()
                    .anyMatch(block -> block instanceof Yaml.Scalar scalar && value.equals(scalar.getValue()));
        }

        // The entries to delete are first given a key of their own, so that the same property can be kept
        // in the other documents of the file, where it has a different value.
        private Tree deleteIfValue(Properties.File file, String value, ExecutionContext ctx) {
            Set<Properties.Entry> matches = FindProperties.find(file, propertyKey, relaxedBinding).stream()
                    .filter(entry -> value.equals(entry.getValue().getText()))
                    .collect(Collectors.toSet());
            if (matches.isEmpty()) {
                return file;
            }
            Properties.File marked = file.withContent(ListUtils.map(file.getContent(), content ->
                    content instanceof Properties.Entry entry && matches.contains(entry) ? entry.withKey(DELETED_KEY) : content));
            return getPropertiesVisitor(DELETED_KEY).visitNonNull(marked, ctx);
        }

        private TreeVisitor<?, ExecutionContext> getYamlVisitor() {
            Recipe yamlRecipe = new org.openrewrite.yaml.DeleteProperty(
                    propertyKey, false, !Boolean.FALSE.equals(relaxedBinding), null);
            return yamlRecipe.getVisitor();
        }

        private TreeVisitor<?, ExecutionContext> getPropertiesVisitor(String propertyKey) {
            Recipe propertiesRecipe = new org.openrewrite.properties.DeleteProperty(
                    propertyKey, !Boolean.FALSE.equals(relaxedBinding));
            return propertiesRecipe.getVisitor();
        }

    }

    @Override
    public boolean equals(@Nullable Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        DeleteSpringBootProperty that = (DeleteSpringBootProperty) o;
        return Objects.equals(propertyKey, that.propertyKey) && Objects.equals(relaxedBinding, that.relaxedBinding) && Objects.equals(pathExpressions, that.pathExpressions) && Objects.equals(propertyValue, that.propertyValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), propertyKey, relaxedBinding, pathExpressions, propertyValue);
    }

    @Override
    public String toString() {
        return "DeleteSpringBootProperty{" +
                "propertyKey='" + propertyKey + '\'' +
                ", relaxedBinding=" + relaxedBinding +
                ", pathExpressions=" + pathExpressions +
                ", propertyValue='" + propertyValue + '\'' +
                '}';
    }

}
