package io.arconia.rewrite.spring.boot.properties.trait;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Cursor;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.TypeUtils;
import org.openrewrite.trait.SimpleTraitMatcher;
import org.openrewrite.trait.Trait;

/**
 * A condition on configuration properties: {@code @ConditionalOnProperty} or {@code @ConditionalOnBooleanProperty}.
 * The key of each property is made of the {@code prefix} attribute, when set, and of one of the names in
 * the {@code name} attribute or in its {@code value} alias.
 */
public final class PropertyCondition implements Trait<J.Annotation> {

    private static final Set<String> CONDITIONS = Set.of(
            "org.springframework.boot.autoconfigure.condition.ConditionalOnProperty",
            "org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty");
    private static final Set<String> NAMES = Set.of("name", "value");
    private static final String PREFIX = "prefix";

    private final Cursor cursor;

    PropertyCondition(Cursor cursor) {
        this.cursor = cursor;
    }

    @Override
    public Cursor getCursor() {
        return cursor;
    }

    // The keys of the properties in the condition, in order.
    public List<String> getKeys() {
        String prefix = prefix(getTree());
        List<String> keys = new ArrayList<>();
        for (J.Literal name : AnnotationArguments.literals(getTree(), NAMES)) {
            keys.add(prefix + StringLiterals.value(name));
        }
        return keys;
    }

    /**
     * Renames the keys of the properties in the condition. A new key outside the prefix is written in full in place
     * of the name, and the prefix is removed, when the condition is on that property alone. Otherwise, the key is
     * left as it is.
     */
    public J.Annotation renameKeys(UnaryOperator<String> renamer) {
        J.Annotation annotation = getTree();
        String prefix = prefix(annotation);
        List<J.Literal> names = AnnotationArguments.literals(annotation, NAMES);
        if (!prefix.isEmpty() && names.size() == 1) {
            String key = prefix + StringLiterals.value(names.getFirst());
            String newKey = renamer.apply(key);
            if (!newKey.equals(key) && !newKey.startsWith(prefix)) {
                return AnnotationArguments.mapLiterals(AnnotationArguments.removeAttribute(annotation, PREFIX), NAMES,
                        name -> StringLiterals.withValue(name, newKey));
            }
        }
        return AnnotationArguments.mapLiterals(annotation, NAMES, name -> {
            String key = prefix + StringLiterals.value(name);
            String newKey = renamer.apply(key);
            return newKey.startsWith(prefix) ? StringLiterals.withValue(name, newKey.substring(prefix.length())) : name;
        });
    }

    // Puts a comment before the names of the properties whose key matches.
    public J.Annotation comment(Predicate<String> keyFilter, String comment) {
        String prefix = prefix(getTree());
        return AnnotationArguments.mapLiterals(getTree(), NAMES, name ->
                keyFilter.test(prefix + StringLiterals.value(name)) ? StringLiterals.withComment(name, comment) : name);
    }

    // The prefix of the keys, ending with a dot unless empty.
    private static String prefix(J.Annotation annotation) {
        List<J.Literal> prefixes = AnnotationArguments.literals(annotation, Set.of(PREFIX));
        String prefix = prefixes.isEmpty() ? null : StringLiterals.value(prefixes.getFirst());
        if (prefix == null || prefix.isEmpty()) {
            return "";
        }
        return prefix.endsWith(".") ? prefix : prefix + ".";
    }

    public static class Matcher extends SimpleTraitMatcher<PropertyCondition> {

        @Override
        protected @Nullable PropertyCondition test(Cursor cursor) {
            if (!(cursor.getValue() instanceof J.Annotation annotation)) {
                return null;
            }
            for (String condition : CONDITIONS) {
                if (TypeUtils.isOfClassType(annotation.getType(), condition)) {
                    // The keys are unknown when the prefix is not a literal, such as a constant.
                    boolean unknownPrefix = AnnotationArguments.hasAttribute(annotation, PREFIX)
                            && AnnotationArguments.literals(annotation, Set.of(PREFIX)).isEmpty();
                    return unknownPrefix || AnnotationArguments.literals(annotation, NAMES).isEmpty() ? null : new PropertyCondition(cursor);
                }
            }
            return null;
        }

    }

}
