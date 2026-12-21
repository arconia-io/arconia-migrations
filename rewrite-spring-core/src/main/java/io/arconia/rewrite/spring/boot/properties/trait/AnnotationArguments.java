package io.arconia.rewrite.spring.boot.properties.trait;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;
import org.openrewrite.java.tree.Expression;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.JContainer;
import org.openrewrite.java.tree.JRightPadded;

/**
 * Helpers for the string literals in the attributes of an annotation, written either as a single literal or as
 * an array of literals.
 */
final class AnnotationArguments {

    private static final String VALUE = "value";

    private AnnotationArguments() {
    }

    // The name of the attribute an argument sets, which is "value" when the name is left out.
    static String name(Expression argument) {
        return argument instanceof J.Assignment assignment && assignment.getVariable() instanceof J.Identifier identifier
                ? identifier.getSimpleName()
                : VALUE;
    }

    static boolean hasAttribute(J.Annotation annotation, String attribute) {
        List<Expression> arguments = annotation.getArguments();
        return arguments != null && arguments.stream().anyMatch(argument -> attribute.equals(name(argument)));
    }

    static List<J.Literal> literals(J.Annotation annotation, Set<String> attributes) {
        List<J.Literal> literals = new ArrayList<>();
        mapLiterals(annotation, attributes, literal -> {
            literals.add(literal);
            return literal;
        });
        return literals;
    }

    /**
     * Maps the string literals of the given attributes. A literal mapped to null is removed, and so is an attribute
     * left without literals. The parentheses of an annotation left without arguments are removed too.
     */
    static J.Annotation mapLiterals(J.Annotation annotation, Set<String> attributes, Function<J.Literal, J.@Nullable Literal> mapper) {
        return mapArguments(annotation, element -> {
            Expression argument = element.getElement();
            if (!attributes.contains(name(argument))) {
                return element;
            }
            Expression value = mapValue(value(argument), mapper);
            return value == null ? null : element.withElement(withValue(argument, value));
        });
    }

    // Removes the argument setting the given attribute.
    static J.Annotation removeAttribute(J.Annotation annotation, String attribute) {
        return mapArguments(annotation, element -> attribute.equals(name(element.getElement())) ? null : element);
    }

    // Maps the arguments of an annotation, where null removes an argument, and removes the parentheses left empty.
    private static J.Annotation mapArguments(J.Annotation annotation,
            Function<JRightPadded<Expression>, @Nullable JRightPadded<Expression>> mapper) {
        JContainer<Expression> arguments = annotation.getPadding().getArguments();
        if (arguments == null) {
            return annotation;
        }
        List<JRightPadded<Expression>> elements = arguments.getPadding().getElements();
        List<JRightPadded<Expression>> mapped = map(elements, mapper);
        if (mapped == elements) {
            return annotation;
        }
        return mapped.isEmpty()
                ? annotation.withArguments(null)
                : annotation.getPadding().withArguments(arguments.getPadding().withElements(mapped));
    }

    private static Expression value(Expression argument) {
        return argument instanceof J.Assignment assignment ? assignment.getAssignment() : argument;
    }

    private static Expression withValue(Expression argument, Expression value) {
        return argument instanceof J.Assignment assignment ? assignment.withAssignment(value) : value;
    }

    private static @Nullable Expression mapValue(Expression value, Function<J.Literal, J.@Nullable Literal> mapper) {
        if (value instanceof J.NewArray array && array.getPadding().getInitializer() != null) {
            JContainer<Expression> initializer = array.getPadding().getInitializer();
            List<JRightPadded<Expression>> elements = initializer.getPadding().getElements();
            List<JRightPadded<Expression>> mapped = map(elements, element -> {
                if (StringLiterals.value(element.getElement()) == null) {
                    return element;
                }
                J.Literal literal = mapper.apply((J.Literal) element.getElement());
                return literal == null ? null : element.withElement(literal);
            });
            if (mapped == elements) {
                return array;
            }
            return mapped.isEmpty() ? null : array.getPadding().withInitializer(initializer.getPadding().withElements(mapped));
        }
        if (StringLiterals.value(value) != null) {
            return mapper.apply((J.Literal) value);
        }
        return value;
    }

    /**
     * Maps the elements of a list, where null removes an element. The first element left takes the place of a removed
     * first element, and the last element left takes the place of a removed last element, so that the list keeps
     * its layout. The same list is returned when no element changes.
     */
    private static <T extends J> List<JRightPadded<T>> map(List<JRightPadded<T>> elements,
            Function<JRightPadded<T>, @Nullable JRightPadded<T>> mapper) {
        List<JRightPadded<T>> result = new ArrayList<>();
        boolean changed = false;
        boolean firstRemoved = false;
        boolean lastRemoved = false;
        for (int i = 0; i < elements.size(); i++) {
            JRightPadded<T> element = elements.get(i);
            JRightPadded<T> mapped = mapper.apply(element);
            changed |= mapped != element;
            if (mapped == null) {
                firstRemoved |= i == 0;
                lastRemoved |= i == elements.size() - 1;
            }
            else {
                result.add(mapped);
            }
        }
        if (!changed) {
            return elements;
        }
        // The comments before the first element left belong to it, so its own prefix is kept with them.
        if (!result.isEmpty() && firstRemoved && result.getFirst().getElement().getPrefix().getComments().isEmpty()) {
            JRightPadded<T> first = result.getFirst();
            result.set(0, first.withElement(first.getElement().withPrefix(elements.getFirst().getElement().getPrefix())));
        }
        if (!result.isEmpty() && lastRemoved) {
            result.set(result.size() - 1, result.getLast().withAfter(elements.getLast().getAfter()));
        }
        return result;
    }

}
