package io.arconia.rewrite.spring.boot.properties.trait;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Cursor;
import org.openrewrite.java.tree.J;
import org.openrewrite.trait.SimpleTraitMatcher;
import org.openrewrite.trait.Trait;

/**
 * A string literal in an annotation that refers to configuration properties through placeholders, such as
 * {@code @Value("${server.port}")} or {@code @Scheduled(cron = "${app.cron:0 0 * * * *}")}. The placeholders
 * in default values are included.
 */
public final class PropertyPlaceholders implements Trait<J.Literal> {

    private static final String PLACEHOLDER_PREFIX = "${";

    // The key of a placeholder ends where its default value or the placeholder itself does.
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^${}:]+)[:}]");

    private final Cursor cursor;

    PropertyPlaceholders(Cursor cursor) {
        this.cursor = cursor;
    }

    @Override
    public Cursor getCursor() {
        return cursor;
    }

    // The keys of the properties the placeholders refer to, in order.
    public List<String> getKeys() {
        String value = StringLiterals.value(getTree());
        return value == null ? List.of() : keys(value);
    }

    /**
     * Renames the keys the placeholders refer to. A key is left as it is when it doesn't read the same in the
     * source code, because of escape sequences.
     */
    public J.Literal renameKeys(UnaryOperator<String> renamer) {
        J.Literal literal = getTree();
        for (String key : new LinkedHashSet<>(getKeys())) {
            String newKey = renamer.apply(key);
            if (!newKey.equals(key)) {
                literal = StringLiterals.replace(literal, PLACEHOLDER_PREFIX + key + "}", PLACEHOLDER_PREFIX + newKey + "}");
                literal = StringLiterals.replace(literal, PLACEHOLDER_PREFIX + key + ":", PLACEHOLDER_PREFIX + newKey + ":");
            }
        }
        return literal;
    }

    // Puts a comment before the literal.
    public J.Literal comment(String comment) {
        return StringLiterals.withComment(getTree(), comment);
    }

    private static List<String> keys(String value) {
        return PLACEHOLDER.matcher(value).results().map(result -> result.group(1)).toList();
    }

    public static class Matcher extends SimpleTraitMatcher<PropertyPlaceholders> {

        @Override
        protected @Nullable PropertyPlaceholders test(Cursor cursor) {
            String value = StringLiterals.value(cursor.getValue());
            if (value == null || keys(value).isEmpty()) {
                return null;
            }
            // An annotation is a sibling of the code it's put on, so only the literals in its arguments are below it.
            return cursor.firstEnclosing(J.Annotation.class) != null ? new PropertyPlaceholders(cursor) : null;
        }

    }

}
