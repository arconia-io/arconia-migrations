package io.arconia.rewrite.spring.boot.properties.trait;

import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Cursor;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.tree.J;
import org.openrewrite.trait.SimpleTraitMatcher;
import org.openrewrite.trait.Trait;

/**
 * A configuration property set in a test through a {@code DynamicPropertyRegistry}, as in
 * {@code registry.add("spring.datasource.url", container::getJdbcUrl)}, with the key written as a string literal.
 */
public final class DynamicPropertyRegistration implements Trait<J.MethodInvocation> {

    private static final MethodMatcher ADD = new MethodMatcher("org.springframework.test.context.DynamicPropertyRegistry add(String, ..)", true);

    private final Cursor cursor;

    DynamicPropertyRegistration(Cursor cursor) {
        this.cursor = cursor;
    }

    @Override
    public Cursor getCursor() {
        return cursor;
    }

    public String getKey() {
        return Objects.requireNonNull(StringLiterals.value(getTree().getArguments().getFirst()));
    }

    public J.MethodInvocation withKey(String key) {
        return getTree().withArguments(Objects.requireNonNull(ListUtils.mapFirst(getTree().getArguments(),
                argument -> StringLiterals.withValue((J.Literal) argument, key))));
    }

    // Puts a comment before the key.
    public J.MethodInvocation comment(String comment) {
        return getTree().withArguments(Objects.requireNonNull(ListUtils.mapFirst(getTree().getArguments(),
                argument -> StringLiterals.withComment((J.Literal) argument, comment))));
    }

    public static class Matcher extends SimpleTraitMatcher<DynamicPropertyRegistration> {

        @Override
        protected @Nullable DynamicPropertyRegistration test(Cursor cursor) {
            return cursor.getValue() instanceof J.MethodInvocation method && ADD.matches(method)
                    && StringLiterals.value(method.getArguments().getFirst()) != null
                    ? new DynamicPropertyRegistration(cursor)
                    : null;
        }

    }

}
