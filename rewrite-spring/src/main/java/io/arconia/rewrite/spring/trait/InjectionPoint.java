package io.arconia.rewrite.spring.trait;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Cursor;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaVisitor;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.TypeUtils;
import org.openrewrite.trait.SimpleTraitMatcher;
import org.openrewrite.trait.Trait;
import org.openrewrite.trait.VisitFunction2;

/**
 * A place where a class receives an object instead of creating it: a field declared without an initializer,
 * or a parameter of a constructor or method. Variables that a class assigns itself, such as initialized
 * fields and local variables, are not injection points.
 */
public class InjectionPoint implements Trait<J.VariableDeclarations> {

    private final Cursor cursor;

    public InjectionPoint(Cursor cursor) {
        this.cursor = cursor;
    }

    @Override
    public Cursor getCursor() {
        return cursor;
    }

    public boolean isParameter() {
        return cursor.getParentTreeCursor().getValue() instanceof J.MethodDeclaration;
    }

    public boolean isField() {
        return !isParameter();
    }

    public static class Matcher extends SimpleTraitMatcher<InjectionPoint> {

        private final @Nullable String fullyQualifiedTypeName;

        // Matches injection points of any type.
        public Matcher() {
            this(null);
        }

        // Matches injection points declared with the given type.
        public Matcher(@Nullable String fullyQualifiedTypeName) {
            this.fullyQualifiedTypeName = fullyQualifiedTypeName;
        }

        @Override
        public <P> TreeVisitor<? extends Tree, P> asVisitor(VisitFunction2<InjectionPoint, P> visitor) {
            return new JavaVisitor<>() {
                @Override
                public J visitVariableDeclarations(J.VariableDeclarations multiVariable, P p) {
                    InjectionPoint injectionPoint = test(getCursor());
                    return injectionPoint != null
                            ? (J) visitor.visit(injectionPoint, p)
                            : super.visitVariableDeclarations(multiVariable, p);
                }
            };
        }

        @Override
        protected @Nullable InjectionPoint test(Cursor cursor) {
            if (!(cursor.getValue() instanceof J.VariableDeclarations multiVariable)) {
                return null;
            }
            if (fullyQualifiedTypeName != null && !TypeUtils.isOfClassType(multiVariable.getType(), fullyQualifiedTypeName)) {
                return null;
            }

            Cursor parent = cursor.getParentTreeCursor();
            boolean parameter = parent.getValue() instanceof J.MethodDeclaration;
            boolean uninitializedField = parent.getValue() instanceof J.Block
                    && parent.getParentTreeCursor().getValue() instanceof J.ClassDeclaration
                    && multiVariable.getVariables().stream().allMatch(variable -> variable.getInitializer() == null);
            return parameter || uninitializedField ? new InjectionPoint(cursor) : null;
        }

    }

}
