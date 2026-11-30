package io.arconia.rewrite.spring.framework7;

import java.util.List;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.AddLiteralMethodArgument;
import org.openrewrite.java.JavaVisitor;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.search.UsesMethod;
import org.openrewrite.java.tree.J;

import io.arconia.rewrite.spring.StatementComments;

/**
 * Replaces the no-argument constructors of {@code ForwardedHeaderFilter} and {@code ForwardedHeaderTransformer},
 * deprecated in Spring Framework 7.1, with the constructor selecting the "X-Forwarded" header family. The
 * deprecated constructors read both header families and used the "X-Forwarded-Prefix" header, so each
 * replacement gets a comment describing what is no longer read.
 */
public class UseExplicitForwardedHeaderConstructors extends Recipe {

    private static final List<String> CONSTRUCTOR_PATTERNS = List.of(
            "org.springframework.web.filter.ForwardedHeaderFilter <constructor>()",
            "org.springframework.web.server.adapter.ForwardedHeaderTransformer <constructor>()");

    private static final List<MethodMatcher> CONSTRUCTORS = CONSTRUCTOR_PATTERNS.stream().map(MethodMatcher::new).toList();

    static final String COMMENT = "Only the X-Forwarded headers are read, and X-Forwarded-Prefix is ignored. " +
            "Pass true to read the Forwarded header instead. Call setUseForwardedPrefix(true) to use the prefix.";

    @Override
    public String getDisplayName() {
        return "Use the explicit constructors of `ForwardedHeaderFilter` and `ForwardedHeaderTransformer`";
    }

    @Override
    public String getDescription() {
        return "Replace the no-argument constructors of `ForwardedHeaderFilter` and `ForwardedHeaderTransformer`, " +
                "deprecated in Spring Framework 7.1, with the constructor that selects the `X-Forwarded` header family, " +
                "matching the Spring Boot default. The deprecated constructors also read the standard `Forwarded` header " +
                "and used the `X-Forwarded-Prefix` header, so a comment above each replacement describes what is no longer read.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(
                Preconditions.or(new UsesMethod<>(CONSTRUCTORS.get(0)), new UsesMethod<>(CONSTRUCTORS.get(1))),
                new JavaVisitor<>() {
                    @Override
                    public J visitNewClass(J.NewClass newClass, ExecutionContext ctx) {
                        J n = super.visitNewClass(newClass, ctx);
                        for (int i = 0; i < CONSTRUCTORS.size(); i++) {
                            if (n instanceof J.NewClass nc && CONSTRUCTORS.get(i).matches(nc)) {
                                J updated = (J) new AddLiteralMethodArgument(CONSTRUCTOR_PATTERNS.get(i), 0, false, "boolean")
                                        .getVisitor().visitNonNull(n, ctx, getCursor().getParentOrThrow());
                                if (updated != n) {
                                    StatementComments.request(getCursor(), COMMENT);
                                }
                                return updated;
                            }
                        }
                        return n;
                    }

                    @Override
                    public J postVisit(J tree, ExecutionContext ctx) {
                        return StatementComments.apply(tree, getCursor());
                    }
                });
    }

}
