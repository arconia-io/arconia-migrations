package io.arconia.rewrite.spring.boot4;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.search.UsesMethod;
import org.openrewrite.java.tree.J;

import io.arconia.rewrite.spring.StatementComments;

/**
 * Flags usages of {@code ServerProperties.getForwardHeadersStrategy()}, deprecated in Spring Boot 4.2.
 * The getter keeps compiling but only reflects the deprecated {@code server.forward-headers-strategy}
 * property, so code relying on it does not see {@code server.request.header.forwarded.strategy}.
 */
public class CommentForwardHeadersStrategyGetter extends Recipe {

    private static final MethodMatcher GET_FORWARD_HEADERS_STRATEGY = new MethodMatcher(
            "org.springframework.boot.web.server.autoconfigure.ServerProperties getForwardHeadersStrategy()", true);

    static final String COMMENT = "getForwardHeadersStrategy() only reflects the deprecated server.forward-headers-strategy property. " +
            "Use getRequest().getHeader().getForwarded().getStrategy() to read server.request.header.forwarded.strategy.";

    @Override
    public String getDisplayName() {
        return "Comment usages of `ServerProperties.getForwardHeadersStrategy()`";
    }

    @Override
    public String getDescription() {
        return "Add a comment above usages of `ServerProperties.getForwardHeadersStrategy()`, deprecated in Spring Boot 4.2. " +
                "The getter only reflects the deprecated `server.forward-headers-strategy` property, so code relying on it " +
                "does not see a strategy configured with `server.request.header.forwarded.strategy`.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(
                new UsesMethod<>(GET_FORWARD_HEADERS_STRATEGY),
                new JavaIsoVisitor<>() {
                    @Override
                    public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
                        J.MethodInvocation m = super.visitMethodInvocation(method, ctx);
                        if (GET_FORWARD_HEADERS_STRATEGY.matches(m)) {
                            StatementComments.request(getCursor(), COMMENT);
                        }
                        return m;
                    }

                    @Override
                    public J.MemberReference visitMemberReference(J.MemberReference memberRef, ExecutionContext ctx) {
                        J.MemberReference m = super.visitMemberReference(memberRef, ctx);
                        if (GET_FORWARD_HEADERS_STRATEGY.matches(m)) {
                            StatementComments.request(getCursor(), COMMENT);
                        }
                        return m;
                    }

                    @Override
                    public J postVisit(J tree, ExecutionContext ctx) {
                        return StatementComments.apply(tree, getCursor());
                    }
                });
    }

}
