package io.arconia.rewrite.spring.boot.properties;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonCreator;

import org.jspecify.annotations.Nullable;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Option;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.properties.tree.Properties;
import org.openrewrite.yaml.tree.Yaml;

/**
 * Comment a property in Spring Boot configuration files, including YAML and properties files.
 * <p>
 * This recipe is a convenient wrapper around the existing {@link org.openrewrite.yaml.CommentOutProperty} and
 * {@link org.openrewrite.properties.AddPropertyComment} recipes, allowing you to add a comment
 * to a property in Spring Boot configuration files at once, without needing to specify the file format.
 * <p>
 * It relies on the {@link FindSpringBootConfigFiles} recipe to find the relevant configuration files based on
 * the provided path matchers.
 */
public class CommentSpringBootProperty extends Recipe {

    @Option(displayName = "Property key",
            description = "The key for the property to comment.",
            example = "spring.ai.ollama.chat.enabled")
    private final String propertyKey;

    @Option(displayName = "Comment",
            description = "The comment to add before the property key.",
            example = "This property is deprecated and will be removed in future versions.")
    private final String comment;

    @Option(displayName = "Comment out property",
            description = "Whether to comment out the property. Defaults to `true`.",
            required = false)
    private final Boolean commentOutProperty;

    @Option(displayName = "Include sub-properties",
            description = """
                    Whether to also comment the properties nested under the property key, such as `<key>.name` and `<key>[0]`. \
                    Defaults to `false`, so that in properties files and flat YAML keys only the property key itself is commented.
                    """,
            required = false)
    @Nullable
    private final Boolean includeSubProperties;

    public CommentSpringBootProperty(String propertyKey, String comment, @Nullable Boolean commentOutProperty) {
        this(propertyKey, comment, commentOutProperty, null);
    }

    @JsonCreator
    public CommentSpringBootProperty(String propertyKey, String comment, @Nullable Boolean commentOutProperty,
            @Nullable Boolean includeSubProperties) {
        this.propertyKey = propertyKey;
        this.comment = comment;
        this.commentOutProperty = commentOutProperty != null ? commentOutProperty : true;
        this.includeSubProperties = includeSubProperties;
    }

    @Override
    public String getDisplayName() {
        return "Add a comment to a Spring Boot configuration property";
    }

    @Override
    public String getDescription() {
        return "Add a comment to a property in Spring Boot configuration files. Optionally, comment out the property itself.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(
                new FindSpringBootConfigFiles(null).getVisitor(),
                new CommentSpringBootPropertyKeyVisitor(propertyKey, comment, commentOutProperty,
                        Boolean.TRUE.equals(includeSubProperties)));
    }

    private static class CommentSpringBootPropertyKeyVisitor extends TreeVisitor<Tree, ExecutionContext> {

        private final String propertyKey;
        private final String comment;
        private final Boolean commentOutProperty;
        private final boolean includeSubProperties;

        public CommentSpringBootPropertyKeyVisitor(String propertyKey, String comment, Boolean commentOutProperty,
                boolean includeSubProperties) {
            this.propertyKey = propertyKey;
            this.comment = comment;
            this.commentOutProperty = commentOutProperty;
            this.includeSubProperties = includeSubProperties;
        }

        @Override
        public @Nullable Tree visit(@Nullable Tree tree, ExecutionContext ctx) {
            if (tree == null) {
                return null;
            }

            Tree result = tree;
            for (String key : includeSubProperties ? matchingKeys(tree) : Set.of(propertyKey)) {
                result = switch (result) {
                    case Yaml.Documents yamlTree -> getYamlVisitor(key).visit(yamlTree, ctx);
                    case Properties.File propertiesTree -> getPropertiesVisitor(key).visit(propertiesTree, ctx);
                    case null, default -> result;
                };
            }
            return result;
        }

        /**
         * The keys in the file for the property itself and the ones nested under it. In YAML, a key with nested
         * ones stands for all of them.
         */
        private Set<String> matchingKeys(Tree tree) {
            Set<String> keys = new LinkedHashSet<>();
            if (tree instanceof Properties.File file) {
                for (Properties.Content content : file.getContent()) {
                    if (content instanceof Properties.Entry entry && matches(entry.getKey())) {
                        keys.add(entry.getKey());
                    }
                }
            }
            else if (tree instanceof Yaml.Documents documents) {
                documents.getDocuments().forEach(document -> collectMatchingKeys(document.getBlock(), "", keys));
            }
            return keys;
        }

        private void collectMatchingKeys(Yaml.Block block, String prefix, Set<String> keys) {
            if (!(block instanceof Yaml.Mapping mapping)) {
                return;
            }
            for (Yaml.Mapping.Entry entry : mapping.getEntries()) {
                String key = prefix + entry.getKey().getValue();
                if (matches(key)) {
                    keys.add(key);
                }
                else {
                    collectMatchingKeys(entry.getValue(), key + ".", keys);
                }
            }
        }

        private boolean matches(String key) {
            return key.equals(propertyKey) || key.startsWith(propertyKey + ".") || key.startsWith(propertyKey + "[");
        }

        private TreeVisitor<?, ExecutionContext> getYamlVisitor(String propertyKey) {
            Recipe yamlRecipe = new org.openrewrite.yaml.CommentOutProperty(
                    propertyKey, comment, commentOutProperty);
            return yamlRecipe.getVisitor();
        }

        private TreeVisitor<?, ExecutionContext> getPropertiesVisitor(String propertyKey) {
            Recipe propertiesRecipe = new org.openrewrite.properties.AddPropertyComment(
                    propertyKey, comment, commentOutProperty);
            return propertiesRecipe.getVisitor();
        }

    }

    @Override
    public boolean equals(@Nullable Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        CommentSpringBootProperty that = (CommentSpringBootProperty) o;
        return Objects.equals(propertyKey, that.propertyKey) && Objects.equals(comment, that.comment) && Objects.equals(commentOutProperty, that.commentOutProperty) && Objects.equals(includeSubProperties, that.includeSubProperties);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), propertyKey, comment, commentOutProperty, includeSubProperties);
    }

    @Override
    public String toString() {
        return "CommentSpringBootProperty{" +
                "propertyKey='" + propertyKey + '\'' +
                ", comment='" + comment + '\'' +
                ", commentOutProperty=" + commentOutProperty +
                ", includeSubProperties=" + includeSubProperties +
                '}';
    }

}
