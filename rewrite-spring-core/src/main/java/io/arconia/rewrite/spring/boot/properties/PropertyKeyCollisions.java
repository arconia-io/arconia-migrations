package io.arconia.rewrite.spring.boot.properties;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Cursor;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Tree;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.internal.NameCaseConvention;
import org.openrewrite.marker.Markers;
import org.openrewrite.properties.tree.Properties;
import org.openrewrite.yaml.tree.Yaml;

/**
 * Prepares a configuration file for renaming a property to a key that is already in use, which happens when several
 * properties are merged into one. The value already stored under the new key is kept, and the old property is removed.
 * When the two values differ, the dropped one is reported in a comment.
 * <p>
 * The documents of a multi-document file are independent, so only properties in the same document can collide.
 */
final class PropertyKeyCollisions {

    private static final String PROPERTIES_DOCUMENT_SEPARATOR = "---";

    private final String oldPropertyKey;
    private final String newPropertyKey;
    private final boolean relaxedBinding;

    PropertyKeyCollisions(String oldPropertyKey, String newPropertyKey, boolean relaxedBinding) {
        this.oldPropertyKey = oldPropertyKey;
        this.newPropertyKey = newPropertyKey;
        this.relaxedBinding = relaxedBinding;
    }

    Tree resolve(Tree tree, ExecutionContext ctx) {
        // The same property in a different format is not a collision.
        if (matches(oldPropertyKey, newPropertyKey)) {
            return tree;
        }
        return switch (tree) {
            case Yaml.Documents documents -> {
                Cursor parent = new Cursor(new Cursor(null, Cursor.ROOT_VALUE), documents);
                yield documents.withDocuments(
                        ListUtils.map(documents.getDocuments(), document -> resolve(document, parent, ctx)));
            }
            case Properties.File file -> resolve(file);
            default -> tree;
        };
    }

    private Yaml.Document resolve(Yaml.Document document, Cursor parent, ExecutionContext ctx) {
        YamlProperty oldProperty = find(document.getBlock(), "", oldPropertyKey);
        YamlProperty newProperty = find(document.getBlock(), "", newPropertyKey);
        if (oldProperty == null || newProperty == null) {
            return document;
        }
        Yaml.Document result = (Yaml.Document) new org.openrewrite.yaml.DeleteProperty(
                oldProperty.key(), false, false, null).getVisitor().visitNonNull(document, ctx, parent);
        if (oldProperty.value().equals(newProperty.value())) {
            return result;
        }
        return (Yaml.Document) new org.openrewrite.yaml.CommentOutProperty(
                newProperty.key(), comment(oldProperty.value()), false).getVisitor().visitNonNull(result, ctx, parent);
    }

    private @Nullable YamlProperty find(Yaml.Block block, String prefix, String propertyKey) {
        if (!(block instanceof Yaml.Mapping mapping)) {
            return null;
        }
        for (Yaml.Mapping.Entry entry : mapping.getEntries()) {
            String key = prefix + entry.getKey().getValue();
            if (entry.getValue() instanceof Yaml.Scalar scalar) {
                if (matches(key, propertyKey)) {
                    return new YamlProperty(key, scalar.getValue());
                }
            }
            else {
                YamlProperty nested = find(entry.getValue(), key + ".", propertyKey);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    private Properties.File resolve(Properties.File file) {
        List<Properties.Content> result = new ArrayList<>();
        List<Properties.Content> document = new ArrayList<>();
        boolean changed = false;
        for (Properties.Content content : file.getContent()) {
            if (content instanceof Properties.Comment comment
                    && PROPERTIES_DOCUMENT_SEPARATOR.equals(comment.getMessage().stripTrailing())) {
                changed |= resolve(document);
                result.addAll(document);
                document.clear();
            }
            document.add(content);
        }
        changed |= resolve(document);
        result.addAll(document);
        return changed ? file.withContent(result) : file;
    }

    private boolean resolve(List<Properties.Content> document) {
        Properties.Entry oldEntry = find(document, oldPropertyKey);
        Properties.Entry newEntry = find(document, newPropertyKey);
        if (oldEntry == null || newEntry == null) {
            return false;
        }

        int oldIndex = document.indexOf(oldEntry);
        document.remove(oldIndex);
        if (oldIndex < document.size() && oldEntry.getPrefix().isEmpty()) {
            document.set(oldIndex, (Properties.Content) document.get(oldIndex).withPrefix(""));
        }

        String oldValue = oldEntry.getValue().getText();
        if (!oldValue.equals(newEntry.getValue().getText())) {
            int newIndex = document.indexOf(Objects.requireNonNull(find(document, newPropertyKey)));
            Properties.Content target = document.get(newIndex);
            document.add(newIndex, new Properties.Comment(Tree.randomId(), target.getPrefix(), Markers.EMPTY,
                    Properties.Comment.Delimiter.HASH_TAG, " " + comment(oldValue)));
            String lineBreak = oldEntry.getPrefix().contains("\r\n") || target.getPrefix().contains("\r\n") ? "\r\n" : "\n";
            document.set(newIndex + 1, (Properties.Content) target.withPrefix(lineBreak));
        }
        return true;
    }

    private Properties.@Nullable Entry find(List<Properties.Content> document, String propertyKey) {
        for (Properties.Content content : document) {
            if (content instanceof Properties.Entry entry && matches(entry.getKey(), propertyKey)) {
                return entry;
            }
        }
        return null;
    }

    private boolean matches(String key, String propertyKey) {
        return relaxedBinding ? NameCaseConvention.equalsRelaxedBinding(key, propertyKey) : key.equals(propertyKey);
    }

    private String comment(String oldValue) {
        return comment(oldPropertyKey, oldValue);
    }

    static String comment(String oldPropertyKey, String oldValue) {
        return "Review this value: '%s' was set to '%s' before the two properties were merged."
                .formatted(oldPropertyKey, oldValue);
    }

    private record YamlProperty(String key, String value) {}

}
