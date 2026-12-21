package io.arconia.rewrite.spring.boot.properties.trait;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Cursor;
import org.openrewrite.java.AnnotationMatcher;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.JavaType;
import org.openrewrite.java.tree.TypeUtils;
import org.openrewrite.trait.SimpleTraitMatcher;
import org.openrewrite.trait.Trait;

/**
 * A test annotation that sets configuration properties inline, as {@code key=value} pairs: {@code @TestPropertySource},
 * {@code @SpringBootTest} and the test slice annotations, such as {@code @WebMvcTest} and {@code @DataJpaTest}.
 * <p>
 * The properties are read from the {@code properties} attribute, and from the {@code value} attribute of
 * {@code @SpringBootTest}, which is an alias for it. A text block can set several properties, one per line.
 */
public final class InlinedTestProperties implements Trait<J.Annotation> {

    private static final String SPRING_BOOT_TEST = "org.springframework.boot.test.context.SpringBootTest";

    // Spring Boot test annotations are bootstrapped by Spring Boot, unlike the test annotations of other libraries.
    private static final AnnotationMatcher BOOTSTRAP_WITH = new AnnotationMatcher("@org.springframework.test.context.BootstrapWith", true);
    private static final AnnotationMatcher TEST_PROPERTY_SOURCE = new AnnotationMatcher("@org.springframework.test.context.TestPropertySource", true);

    private final Cursor cursor;

    InlinedTestProperties(Cursor cursor) {
        this.cursor = cursor;
    }

    @Override
    public Cursor getCursor() {
        return cursor;
    }

    // The properties the annotation sets, in order.
    public List<Property> getProperties() {
        List<Property> properties = new ArrayList<>();
        for (J.Literal literal : AnnotationArguments.literals(getTree(), attributes(getTree()))) {
            properties.addAll(properties(literal));
        }
        return properties;
    }

    /**
     * Maps the properties the annotation sets. A property mapped to null is removed, and so is an attribute left
     * without properties. A property keeps its value when the value can't be changed without rewriting escape
     * sequences.
     */
    public J.Annotation map(Function<Property, @Nullable Property> mapper) {
        return AnnotationArguments.mapLiterals(getTree(), attributes(getTree()), literal -> map(literal, mapper));
    }

    // Puts a comment before the literals setting a property whose key matches.
    public J.Annotation comment(Predicate<String> keyFilter, String comment) {
        return AnnotationArguments.mapLiterals(getTree(), attributes(getTree()), literal ->
                properties(literal).stream().map(Property::key).anyMatch(keyFilter) ? StringLiterals.withComment(literal, comment) : literal);
    }

    private static List<Property> properties(J.Literal literal) {
        List<Property> properties = new ArrayList<>();
        StringLiterals.Lines lines = StringLiterals.Lines.of(literal);
        for (int i = 0; lines != null && i < lines.size(); i++) {
            PropertyLine line = PropertyLine.parse(lines.value(i));
            if (line != null) {
                properties.add(line.property());
            }
        }
        return properties;
    }

    private static J.@Nullable Literal map(J.Literal literal, Function<Property, @Nullable Property> mapper) {
        StringLiterals.Lines lines = StringLiterals.Lines.of(literal);
        if (lines == null) {
            return literal;
        }
        boolean removed = false;
        // Backwards, so that removing a line doesn't shift the ones still to visit.
        for (int i = lines.size() - 1; i >= 0; i--) {
            PropertyLine line = PropertyLine.parse(lines.value(i));
            if (line == null) {
                continue;
            }
            Property mapped = mapper.apply(line.property());
            if (mapped == null) {
                lines.remove(i);
                removed = true;
            }
            else if (!mapped.equals(line.property())) {
                line.update(lines, i, mapped);
            }
        }
        return removed && lines.isBlank() ? null : lines.applyTo(literal);
    }

    // A line setting a property, split into the indentation, the key, the separator and the value.
    private record PropertyLine(String indentation, String key, String separator, String value) {

        // The key ends with the first '=', ':' or whitespace, as in a properties file. Comments are not properties.
        private static final Pattern PROPERTY = Pattern.compile("^(\\s*)([^\\s=:#!][^\\s=:]*)(?:(\\s*[=:]\\s*|\\s+)(.*))?$");

        static @Nullable PropertyLine parse(String line) {
            java.util.regex.Matcher matcher = PROPERTY.matcher(line);
            if (!matcher.matches()) {
                return null;
            }
            return new PropertyLine(matcher.group(1), matcher.group(2),
                    Objects.requireNonNullElse(matcher.group(3), ""), Objects.requireNonNullElse(matcher.group(4), ""));
        }

        Property property() {
            return new Property(key, value);
        }

        /**
         * Writes the property in place of this line, in both the value and the source code of the literal. The key
         * and the separator read the same in the source code, since they hold no escape sequences. The value only
         * changes when both the old and the new one read the same too, apart from the trailing whitespace a text block
         * drops from its value.
         */
        void update(StringLiterals.Lines lines, int index, Property property) {
            String source = lines.source(index);
            int keyStart = source.indexOf(key);
            if (keyStart < 0 || !source.substring(0, keyStart).isBlank() || !source.startsWith(separator, keyStart + key.length())) {
                return;
            }
            String sourceIndentation = source.substring(0, keyStart);
            String sourceValue = source.substring(keyStart + key.length() + separator.length());
            boolean plainValue = sourceValue.startsWith(value) && sourceValue.substring(value.length()).isBlank()
                    && StringLiterals.isPlain(property.value());

            String newValue = plainValue ? property.value() : value;
            String newSourceValue = plainValue ? newValue + sourceValue.substring(value.length()) : sourceValue;
            String newSeparator = separator.isEmpty() && !newValue.isEmpty() ? "=" : separator;
            lines.set(index,
                    indentation + property.key() + newSeparator + newValue,
                    sourceIndentation + property.key() + newSeparator + newSourceValue);
        }

    }

    private static Set<String> attributes(J.Annotation annotation) {
        return TypeUtils.isOfClassType(annotation.getType(), SPRING_BOOT_TEST) ? Set.of("properties", "value") : Set.of("properties");
    }

    // A property set by a test annotation.
    public record Property(String key, String value) {
    }

    public static class Matcher extends SimpleTraitMatcher<InlinedTestProperties> {

        @Override
        protected @Nullable InlinedTestProperties test(Cursor cursor) {
            if (!(cursor.getValue() instanceof J.Annotation annotation) || annotation.getArguments() == null) {
                return null;
            }
            JavaType.FullyQualified type = TypeUtils.asFullyQualified(annotation.getType());
            if (type == null || !(BOOTSTRAP_WITH.matchesAnnotationOrMetaAnnotation(type) || TEST_PROPERTY_SOURCE.matchesAnnotationOrMetaAnnotation(type))) {
                return null;
            }
            return AnnotationArguments.literals(annotation, attributes(annotation)).isEmpty() ? null : new InlinedTestProperties(cursor);
        }

    }

}
