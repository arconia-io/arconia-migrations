package io.arconia.rewrite.spring.boot4;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Cursor;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.java.JavaTemplate;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.Space;
import org.openrewrite.java.tree.TypeUtils;

/**
 * Adds an annotation to a class declaration without reformatting the annotations already there.
 * <p>
 * Applying a {@link JavaTemplate} with {@code addAnnotation} coordinates auto-formats the whole
 * class declaration up to its name, rewriting the layout of every existing annotation (for example,
 * the continuation indent and array braces of {@code @SpringBootTest(properties = { ... })}).
 * Only the generated annotation is taken from the template result and spliced into the original
 * annotations, reusing the whitespace that separates them.
 */
final class ClassAnnotations {

    private static final Comparator<J.Annotation> BY_SIMPLE_NAME = Comparator.comparing(J.Annotation::getSimpleName);

    private ClassAnnotations() {
    }

    static J.ClassDeclaration add(J.ClassDeclaration classDecl, Cursor cursor, JavaTemplate template, String annotationType) {
        J.ClassDeclaration templated = template.apply(cursor, classDecl.getCoordinates().addAnnotation(BY_SIMPLE_NAME));
        List<J.Annotation> annotations = classDecl.getLeadingAnnotations();
        J.Annotation added = find(templated.getLeadingAnnotations(), annotationType);
        if (annotations.isEmpty() || added == null) {
            return templated;
        }

        Space separator = Space.build(separator(classDecl).getWhitespace(), Collections.emptyList());
        List<J.Annotation> result = ListUtils.insertInOrder(annotations, added, BY_SIMPLE_NAME);
        int index = result.indexOf(added);
        if (index == 0) {
            // The new annotation takes the place of the first one, which moves to its own line.
            result.set(0, added.withPrefix(annotations.get(0).getPrefix()));
            result.set(1, result.get(1).withPrefix(separator));
        }
        else {
            result.set(index, added.withPrefix(separator));
        }
        return classDecl.withLeadingAnnotations(result);
    }

    private static J.@Nullable Annotation find(List<J.Annotation> annotations, String annotationType) {
        for (J.Annotation annotation : annotations) {
            if (TypeUtils.isOfClassType(annotation.getType(), annotationType)) {
                return annotation;
            }
        }
        return null;
    }

    // The whitespace after the first annotation: before the second annotation, the first modifier or the class keyword.
    private static Space separator(J.ClassDeclaration classDecl) {
        if (classDecl.getLeadingAnnotations().size() > 1) {
            return classDecl.getLeadingAnnotations().get(1).getPrefix();
        }
        if (!classDecl.getModifiers().isEmpty()) {
            return classDecl.getModifiers().get(0).getPrefix();
        }
        return classDecl.getPadding().getKind().getPrefix();
    }

}
