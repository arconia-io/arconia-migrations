package io.arconia.rewrite.framework.testcontainers;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaParser;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.JavaVisitor;
import org.openrewrite.java.MethodMatcher;
import org.openrewrite.java.search.UsesType;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.JavaType;
import org.openrewrite.java.tree.Space;
import org.openrewrite.java.tree.TypeUtils;

/**
 * Replaces {@code LangfuseContainer.getOtlpTracesUrl()} and {@code LangfuseContainer.OTLP_TRACES_PATH} with
 * {@code getOtlpHttpUrl()} and {@code OTLP_PATH}, which leave out the path for traces, so it's appended to them.
 */
public class UseLangfuseOtlpHttpUrl extends Recipe {

    private static final String FQN_LANGFUSE_CONTAINER = "io.arconia.testcontainers.langfuse.LangfuseContainer";

    private static final MethodMatcher OLD_METHOD_MATCHER = new MethodMatcher(FQN_LANGFUSE_CONTAINER + " getOtlpTracesUrl()");

    private static final String NEW_METHOD = "getOtlpHttpUrl";

    private static final String OLD_CONSTANT = "OTLP_TRACES_PATH";

    private static final String NEW_CONSTANT = "OTLP_PATH";

    // The part of the class in Arconia 1.0 that the templates use.
    private static final String LANGFUSE_CONTAINER_STUB = """
            package io.arconia.testcontainers.langfuse;

            public class LangfuseContainer {
                public native String getOtlpHttpUrl();
            }
            """;

    private static final String TRACES_PATH = " + \"/v1/traces\"";

    @Override
    public String getDisplayName() {
        return "Use `LangfuseContainer.getOtlpHttpUrl()` instead of `getOtlpTracesUrl()`";
    }

    @Override
    public String getDescription() {
        return "Replace `LangfuseContainer.getOtlpTracesUrl()` and `LangfuseContainer.OTLP_TRACES_PATH` with `getOtlpHttpUrl()` and `OTLP_PATH`, appending the `/v1/traces` path that they leave out.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(new UsesType<>(FQN_LANGFUSE_CONTAINER, true), new JavaVisitor<>() {

            @Override
            public J visitImport(J.Import anImport, ExecutionContext ctx) {
                // The static import of the constant is removed along with its usages.
                return anImport;
            }

            @Override
            public J visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
                J.MethodInvocation m = (J.MethodInvocation) super.visitMethodInvocation(method, ctx);
                if (!OLD_METHOD_MATCHER.matches(method) || m.getMethodType() == null) {
                    return m;
                }
                JavaType.Method type = m.getMethodType().withName(NEW_METHOD);
                return appendTracesPath(m.withName(m.getName().withSimpleName(NEW_METHOD).withType(type)).withMethodType(type), m);
            }

            @Override
            public J visitMemberReference(J.MemberReference memberRef, ExecutionContext ctx) {
                if (!OLD_METHOD_MATCHER.matches(memberRef)) {
                    return super.visitMemberReference(memberRef, ctx);
                }
                // The concatenation can't be a method reference.
                Expression containing = memberRef.getContaining();
                if (isTypeName(containing)) {
                    return lambdaTemplate("container -> container")
                            .apply(getCursor(), memberRef.getCoordinates().replace());
                }
                return lambdaTemplate("() -> #{any(" + FQN_LANGFUSE_CONTAINER + ")}")
                        .apply(getCursor(), memberRef.getCoordinates().replace(), containing);
            }

            @Override
            public J visitFieldAccess(J.FieldAccess fieldAccess, ExecutionContext ctx) {
                if (!isOldConstant(fieldAccess.getName())) {
                    return super.visitFieldAccess(fieldAccess, ctx);
                }
                return appendTracesPath(fieldAccess.withName(rename(fieldAccess.getName())), fieldAccess);
            }

            @Override
            public J visitIdentifier(J.Identifier identifier, ExecutionContext ctx) {
                if (!isOldConstant(identifier)) {
                    return super.visitIdentifier(identifier, ctx);
                }
                maybeRemoveImport(FQN_LANGFUSE_CONTAINER + "." + OLD_CONSTANT);
                maybeAddImport(FQN_LANGFUSE_CONTAINER, NEW_CONSTANT, false);
                return appendTracesPath(rename(identifier), identifier);
            }

            private JavaTemplate lambdaTemplate(String lambdaStart) {
                return JavaTemplate.builder(lambdaStart + "." + NEW_METHOD + "()" + TRACES_PATH)
                        .contextSensitive()
                        .javaParser(JavaParser.fromJavaVersion().dependsOn(LANGFUSE_CONTAINER_STUB))
                        .build();
            }

            private J appendTracesPath(Expression replacement, Expression original) {
                return JavaTemplate.builder("#{any(java.lang.String)}" + TRACES_PATH)
                        .build()
                        .apply(getCursor(), original.getCoordinates().replace(), replacement.withPrefix(Space.EMPTY))
                        .withPrefix(original.getPrefix());
            }
        });
    }

    private static boolean isTypeName(Expression expression) {
        return switch (expression) {
            case J.Identifier identifier -> identifier.getFieldType() == null && !identifier.getSimpleName().equals("this")
                    && !identifier.getSimpleName().equals("super");
            case J.FieldAccess fieldAccess -> fieldAccess.getName().getFieldType() == null;
            default -> false;
        };
    }

    private static boolean isOldConstant(J.Identifier identifier) {
        JavaType.Variable variable = identifier.getFieldType();
        return OLD_CONSTANT.equals(identifier.getSimpleName()) && variable != null
                && TypeUtils.isOfClassType(variable.getOwner(), FQN_LANGFUSE_CONTAINER);
    }

    private static J.Identifier rename(J.Identifier identifier) {
        JavaType.Variable variable = identifier.getFieldType();
        return identifier.withSimpleName(NEW_CONSTANT)
                .withFieldType(variable != null ? variable.withName(NEW_CONSTANT) : null);
    }

}
