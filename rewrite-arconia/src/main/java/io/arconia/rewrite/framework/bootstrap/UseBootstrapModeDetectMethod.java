package io.arconia.rewrite.framework.bootstrap;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Cursor;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaParser;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.JavaVisitor;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.search.UsesMethod;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;

/**
 * Replaces {@code BootstrapMode.isDev()} and {@code BootstrapMode.isTest()} with a comparison
 * of the result of {@code BootstrapMode.detect()}.
 */
public class UseBootstrapModeDetectMethod extends Recipe {

    private static final String FQN_BOOTSTRAP_MODE = "io.arconia.core.bootstrap.BootstrapMode";

    private static final MethodMatcher IS_DEV_MATCHER = new MethodMatcher(FQN_BOOTSTRAP_MODE + " isDev()");

    private static final MethodMatcher IS_TEST_MATCHER = new MethodMatcher(FQN_BOOTSTRAP_MODE + " isTest()");

    @Override
    public String getDisplayName() {
        return "Use `BootstrapMode.detect()` instead of `isDev()` and `isTest()`";
    }

    @Override
    public String getDescription() {
        return "Replace `BootstrapMode.isDev()` and `BootstrapMode.isTest()` with a comparison of the result of `BootstrapMode.detect()`.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(
                Preconditions.or(new UsesMethod<>(IS_DEV_MATCHER), new UsesMethod<>(IS_TEST_MATCHER)),
                new JavaVisitor<>() {
                    @Override
                    public J visitUnary(J.Unary unary, ExecutionContext ctx) {
                        // Handled before the method call inside it, so that "!isDev()" becomes "!=".
                        if (unary.getOperator() == J.Unary.Type.Not) {
                            String mode = findMode(unary.getExpression().unwrap());
                            if (mode != null) {
                                return compare("!=", mode, getCursor(), unary, ctx);
                            }
                        }
                        return super.visitUnary(unary, ctx);
                    }

                    @Override
                    public J visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
                        String mode = findMode(method);
                        if (mode != null) {
                            return compare("==", mode, getCursor(), method, ctx);
                        }
                        return super.visitMethodInvocation(method, ctx);
                    }

                    private J compare(String operator, String mode, Cursor cursor, Expression expression, ExecutionContext ctx) {
                        maybeAddImport(FQN_BOOTSTRAP_MODE);
                        maybeRemoveImport(FQN_BOOTSTRAP_MODE + ".isDev");
                        maybeRemoveImport(FQN_BOOTSTRAP_MODE + ".isTest");
                        return JavaTemplate.builder("BootstrapMode.detect() %s BootstrapMode.%s".formatted(operator, mode))
                                .imports(FQN_BOOTSTRAP_MODE)
                                .javaParser(JavaParser.fromJavaVersion().classpathFromResources(ctx, "arconia-core-bootstrap-0.35"))
                                .build()
                                .apply(cursor, expression.getCoordinates().replace());
                    }
                }
        );
    }

    private static @Nullable String findMode(Expression expression) {
        if (IS_DEV_MATCHER.matches(expression)) {
            return "DEV";
        }
        if (IS_TEST_MATCHER.matches(expression)) {
            return "TEST";
        }
        return null;
    }

}
