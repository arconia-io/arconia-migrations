package io.arconia.rewrite.spring.boot.properties.trait;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Tree;
import org.openrewrite.java.tree.Comment;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.Space;
import org.openrewrite.java.tree.TextComment;
import org.openrewrite.marker.Markers;

/**
 * Helpers for the string literals that hold property keys.
 */
final class StringLiterals {

    private static final String TEXT_BLOCK_DELIMITER = "\"\"\"";

    private StringLiterals() {
    }

    // Whether the text reads the same in the source code of a literal, without escape sequences.
    static boolean isPlain(String text) {
        return text.chars().noneMatch(c -> c == '\\' || c == '"' || c == '\n' || c == '\r');
    }

    static @Nullable String value(@Nullable Tree tree) {
        return tree instanceof J.Literal literal && literal.getValue() instanceof String value && literal.getValueSource() != null
                ? value
                : null;
    }

    // A literal holding the given text, which is expected not to need escaping, like a property key.
    static J.Literal withValue(J.Literal literal, String value) {
        if (value.equals(literal.getValue())) {
            return literal;
        }
        return literal.withValue(value).withValueSource("\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"");
    }

    // Replaces some text in a literal, provided the text reads the same in the source code, without escape sequences.
    static J.Literal replace(J.Literal literal, String target, String replacement) {
        String value = value(literal);
        String source = literal.getValueSource();
        if (value == null || source == null || !value.contains(target) || !source.contains(target)) {
            return literal;
        }
        return literal.withValue(value.replace(target, replacement)).withValueSource(source.replace(target, replacement));
    }

    // Puts a block comment before the literal, unless it is already there. The text can't end the comment early.
    static J.Literal withComment(J.Literal literal, String comment) {
        String text = " " + comment.replace("*/", "* /") + " ";
        Space prefix = literal.getPrefix();
        for (Comment existing : prefix.getComments()) {
            if (existing instanceof TextComment textComment && textComment.getText().equals(text)) {
                return literal;
            }
        }
        List<Comment> comments = new ArrayList<>(prefix.getComments());
        comments.add(new TextComment(true, text, " ", Markers.EMPTY));
        return literal.withPrefix(prefix.withComments(comments));
    }

    /**
     * The lines of a string literal, both as they are in the value and as they are written in the source code.
     * Each value line matches the source line with the same index. The lines of a text block lose their indentation
     * in the value, but keep the same content.
     */
    static final class Lines {

        private final String open;
        private final String close;
        private final List<String> values;
        private final List<String> sources;

        private Lines(String open, String close, List<String> values, List<String> sources) {
            this.open = open;
            this.close = close;
            this.values = values;
            this.sources = sources;
        }

        // The lines of a literal, or null when the lines of the value don't match the ones of the source code.
        static @Nullable Lines of(J.Literal literal) {
            String value = StringLiterals.value(literal);
            String source = literal.getValueSource();
            if (value == null || source == null) {
                return null;
            }

            String open;
            String close;
            if (source.startsWith(TEXT_BLOCK_DELIMITER) && source.endsWith(TEXT_BLOCK_DELIMITER)) {
                int lineBreak = source.indexOf('\n');
                if (lineBreak < 0) {
                    return null;
                }
                open = source.substring(0, lineBreak + 1);
                close = TEXT_BLOCK_DELIMITER;
            }
            else if (source.length() >= 2 && source.startsWith("\"") && source.endsWith("\"")) {
                open = "\"";
                close = "\"";
            }
            else {
                return null;
            }

            String body = source.substring(open.length(), source.length() - close.length());
            List<String> values = new ArrayList<>(Arrays.asList(value.split("\n", -1)));
            List<String> sources = new ArrayList<>(Arrays.asList(body.split("\n", -1)));
            return values.size() == sources.size() ? new Lines(open, close, values, sources) : null;
        }

        int size() {
            return values.size();
        }

        String value(int index) {
            return values.get(index);
        }

        String source(int index) {
            return sources.get(index);
        }

        void set(int index, String value, String source) {
            values.set(index, value);
            sources.set(index, source);
        }

        void remove(int index) {
            values.remove(index);
            sources.remove(index);
        }

        boolean isBlank() {
            return values.stream().allMatch(String::isBlank);
        }

        J.Literal applyTo(J.Literal literal) {
            String value = String.join("\n", values);
            String source = open + String.join("\n", sources) + close;
            return value.equals(literal.getValue()) && source.equals(literal.getValueSource())
                    ? literal
                    : literal.withValue(value).withValueSource(source);
        }

    }

}
