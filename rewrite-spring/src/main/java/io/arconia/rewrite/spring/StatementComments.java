package io.arconia.rewrite.spring;

import java.util.List;

import org.openrewrite.Cursor;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.java.tree.Comment;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.Space;
import org.openrewrite.java.tree.TextComment;
import org.openrewrite.marker.Markers;

/**
 * Leaves a comment above the statement enclosing an element, for changes that need a manual review.
 * A visitor requests the comment from any nested element with {@link #request(Cursor, String)} and
 * writes it from its {@code postVisit} method with {@link #apply(J, Cursor)}.
 */
public final class StatementComments {

    private static final String MESSAGE_KEY = StatementComments.class.getName();

    private StatementComments() {}

    // Requests a comment on the closest enclosing element that sits directly in a block.
    public static void request(Cursor cursor, String text) {
        Cursor statement = cursor;
        while (!(statement.getParentTreeCursor().getValue() instanceof J.Block)) {
            statement = statement.getParentTreeCursor();
            if (statement.isRoot()) {
                return;
            }
        }
        statement.putMessage(MESSAGE_KEY, text);
    }

    // Writes the comment requested for this element, if any. A comment that is already there is not repeated.
    public static <T extends J> T apply(T tree, Cursor cursor) {
        String text = cursor.pollMessage(MESSAGE_KEY);
        if (text == null) {
            return tree;
        }

        Space prefix = tree.getPrefix();
        List<Comment> comments = prefix.getComments();
        for (Comment comment : comments) {
            if (comment instanceof TextComment textComment && textComment.getText().contains(text)) {
                return tree;
            }
        }

        String whitespace = comments.isEmpty() ? prefix.getWhitespace() : comments.getLast().getSuffix();
        int lineBreak = whitespace.lastIndexOf('\n');
        TextComment comment = lineBreak >= 0
                ? new TextComment(false, " " + text, whitespace.substring(lineBreak), Markers.EMPTY)
                : new TextComment(true, " " + text + " ", " ", Markers.EMPTY);
        return tree.withPrefix(prefix.withComments(ListUtils.concat(comments, comment)));
    }

}
